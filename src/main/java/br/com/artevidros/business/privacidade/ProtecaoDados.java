package br.com.artevidros.business.privacidade;

import br.com.artevidros.business.privacidade.CampoProtegido.Tipo;
import br.com.artevidros.business.propostas.ArmazenamentoArquivos;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Migração e troca de chave dos dados pessoais (HU-32, FR-009 e FR-010): preencher, verificar e regravar. Tudo em lotes
 * por {@code id}, idempotente, retomável, com trava consultiva do PostgreSQL. Os relatórios têm só contagens.
 */
@Service
public class ProtecaoDados {
    static final int LOTE = 500;
    static final long TRAVA = 3_203_201L;
    private static final ObjectMapper JSON = new ObjectMapper();

    /** Contagens de uma coluna: nunca traz valor. */
    public record Linha(String campo, long total, long pendentes, long divergencias, long alterados) {}

    /** Resultado de uma execução; {@code semDivergencia} decide o código de saída. */
    public record Relatorio(String comando, List<Linha> linhas, int arquivosPendentes, int arquivosAlterados) {
        public boolean semDivergencia() {
            return arquivosPendentes == 0 && linhas.stream().allMatch(l -> l.pendentes() == 0 && l.divergencias() == 0);
        }

        public String texto() {
            StringBuilder sb = new StringBuilder("comando=").append(comando).append('\n');
            for (Linha l : linhas) {
                sb.append(l.campo()).append(" total=").append(l.total()).append(" pendentes=").append(l.pendentes())
                        .append(" divergencias=").append(l.divergencias()).append(" alterados=").append(l.alterados())
                        .append('\n');
            }
            sb.append("arquivos pendentes=").append(arquivosPendentes).append(" alterados=").append(arquivosAlterados)
                    .append('\n');
            return sb.append(semDivergencia() ? "resultado=OK" : "resultado=DIVERGENCIA").toString();
        }
    }

    /** Situação para a tela de privacidade: identificador da chave e contagens, nunca valores. */
    public record Situacao(String idChave, Map<String, Long> valoresPorChave, String fase, long pendentesMigracao,
            long solicitacoesAbertas) {}

    private final JdbcTemplate jdbc;
    private final CifradorCampo cifrador;
    private final ArmazenamentoArquivos arquivos;
    private final DataSource dataSource;
    private final TransactionTemplate tx;

    public ProtecaoDados(JdbcTemplate jdbc, CifradorCampo cifrador, ArmazenamentoArquivos arquivos, DataSource dataSource,
            PlatformTransactionManager transacoes) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
        this.arquivos = arquivos;
        this.dataSource = dataSource;
        this.tx = new TransactionTemplate(transacoes);
    }

    public String fase() {
        return jdbc.queryForObject("SELECT fase FROM lgpd_controle WHERE unico", String.class);
    }

    private List<CampoProtegido> campos() {
        boolean contraido = "CONTRAIDO".equals(fase());
        return InventarioProtegido.CAMPOS.stream().filter(this::existe).map(c -> contraido ? c.contraido() : c).toList();
    }

    /**
     * Colunas criadas depois da contração (V34_6) ainda não existem no banco legado parado antes dela; só essas podem
     * faltar. Qualquer outra coluna ausente continua sendo erro.
     */
    private boolean existe(CampoProtegido c) {
        if (!InventarioProtegido.POSTERIORES.contains(c.rotulo())) {
            return true;
        }
        Long n = jdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public'"
                + " AND table_name = ? AND column_name = ?", Long.class, c.tabela(), c.cif());
        return n != null && n > 0;
    }

    /** Cifra os valores em claro que ainda não têm par cifrado, calcula os índices e cifra os arquivos antigos. */
    public Relatorio preencher() {
        return comTrava("preencher", () -> {
            List<Linha> linhas = new ArrayList<>();
            for (CampoProtegido c : campos()) {
                long alterados = c.temClaro() ? preencherCampo(c) : 0;
                linhas.add(new Linha(c.rotulo(), total(c), pendentes(c), 0, alterados));
            }
            int alterados = arquivosMigrar();
            Relatorio r = new Relatorio("preencher", linhas, arquivosEmClaro(), alterados);
            if (r.semDivergencia() && "EXPANDIDO".equals(fase())) {
                jdbc.update("UPDATE lgpd_controle SET fase = 'PREENCHIDO' WHERE unico");
            }
            return r;
        });
    }

    /** Decifra tudo e compara com o claro e com os índices; só com zero divergência a fase passa a VERIFICADO. */
    public Relatorio verificar() {
        return comTrava("verificar", () -> {
            List<Linha> linhas = new ArrayList<>();
            for (CampoProtegido c : campos()) {
                linhas.add(new Linha(c.rotulo(), total(c), pendentes(c), verificarCampo(c), 0));
            }
            Relatorio r = new Relatorio("verificar", linhas, arquivosEmClaro(), 0);
            String fase = fase();
            if (!"CONTRAIDO".equals(fase)) {
                if (r.semDivergencia()) {
                    jdbc.update("UPDATE lgpd_controle SET fase = 'VERIFICADO', verificado_em = now() WHERE unico");
                } else if ("VERIFICADO".equals(fase)) {
                    jdbc.update("UPDATE lgpd_controle SET fase = 'PREENCHIDO' WHERE unico");
                }
            }
            return r;
        });
    }

    /**
     * Troca de chave: regrava com a chave atual os valores, os arquivos e os índices. Em {@code pendentes} vai o que
     * ainda usa outra chave (zero para poder retirar a chave anterior).
     */
    public Relatorio regravar() {
        return comTrava("regravar", () -> {
            List<Linha> linhas = new ArrayList<>();
            for (CampoProtegido c : campos()) {
                long alterados = regravarCampo(c);
                linhas.add(new Linha(c.rotulo(), total(c), comOutraChave(c), 0, alterados));
            }
            int alterados = arquivosMigrar();
            return new Relatorio("regravar", linhas, arquivosEmClaro() + arquivosOutraChave(), alterados);
        });
    }

    public Situacao situacao() {
        Map<String, Long> porChave = new LinkedHashMap<>();
        long pendentes = 0;
        for (CampoProtegido c : campos()) {
            jdbc.query("SELECT substring(" + c.cif() + " from 2 for position(':' in " + c.cif() + ") - 2) AS k, count(*) AS n"
                    + " FROM " + c.tabela() + " WHERE " + c.cif() + " IS NOT NULL GROUP BY 1",
                    rs -> {
                        porChave.merge(rs.getString("k"), rs.getLong("n"), Long::sum);
                    });
            pendentes += pendentes(c);
        }
        pendentes += arquivosEmClaro();
        Long abertas = jdbc.queryForObject("SELECT count(*) FROM solicitacoes_titular WHERE atendida_em IS NULL", Long.class);
        return new Situacao(cifrador.idChave(), porChave, fase(), pendentes, abertas == null ? 0 : abertas);
    }

    // ---- preencher

    private long preencherCampo(CampoProtegido c) {
        long alterados = 0;
        long ultimo = 0;
        while (true) {
            final long de = ultimo;
            List<Object[]> lote = jdbc.query("SELECT id, " + leitura(c) + " AS v FROM " + c.tabela() + " WHERE id > ? AND "
                    + c.cif() + " IS NULL AND " + c.claro() + " IS NOT NULL AND " + naoVazio(c) + " ORDER BY id LIMIT "
                    + LOTE, (rs, n) -> new Object[] {rs.getLong("id"), valorDe(c, rs)}, de);
            if (lote.isEmpty()) {
                return alterados;
            }
            tx.executeWithoutResult(s -> {
                for (Object[] linha : lote) {
                    String valor = (String) linha[1];
                    if (c.temIndice()) {
                        jdbc.update("UPDATE " + c.tabela() + " SET " + c.cif() + " = ?, " + c.idx() + " = ? WHERE id = ?"
                                + " AND " + c.cif() + " IS NULL", cifrador.cifrar(valor), indice(c, valor), linha[0]);
                    } else {
                        jdbc.update("UPDATE " + c.tabela() + " SET " + c.cif() + " = ? WHERE id = ? AND " + c.cif()
                                + " IS NULL", cifrador.cifrar(valor), linha[0]);
                    }
                }
            });
            alterados += lote.size();
            ultimo = (Long) lote.get(lote.size() - 1)[0];
        }
    }

    // ---- verificar

    private long verificarCampo(CampoProtegido c) {
        long divergencias = 0;
        long ultimo = 0;
        String claro = c.temClaro() ? ", " + leitura(c) + " AS v" : "";
        while (true) {
            List<Object[]> lote = jdbc.query("SELECT id, " + c.cif() + " AS cif" + (c.temIndice() ? ", " + c.idx() + " AS idx" : "")
                    + claro + " FROM " + c.tabela() + " WHERE id > ? AND " + c.cif() + " IS NOT NULL ORDER BY id LIMIT " + LOTE,
                    (rs, n) -> new Object[] {rs.getLong("id"), rs.getString("cif"), c.temIndice() ? rs.getString("idx") : null,
                            c.temClaro() ? valorDe(c, rs) : null}, ultimo);
            if (lote.isEmpty()) {
                return divergencias;
            }
            for (Object[] l : lote) {
                if (!confere(c, (String) l[1], (String) l[2], (String) l[3])) {
                    divergencias++;
                }
            }
            ultimo = (Long) lote.get(lote.size() - 1)[0];
        }
    }

    private boolean confere(CampoProtegido c, String cif, String idxGravado, String claro) {
        String valor;
        try {
            valor = cifrador.decifrar(cif);
        } catch (IllegalStateException e) {
            return false;
        }
        if (c.temClaro() && claro != null && !iguais(c, valor, claro)) {
            return false;
        }
        if (c.temIndice()) {
            return valor != null && cifrador.indices(c.contexto(), c.normalizador().apply(valor)).contains(idxGravado);
        }
        return true;
    }

    private static boolean iguais(CampoProtegido c, String decifrado, String claro) {
        if (c.tipo() == Tipo.JSON) {
            try {
                return JSON.readTree(decifrado).equals(JSON.readTree(claro));
            } catch (RuntimeException e) {
                return false;
            }
        }
        return decifrado.equals(claro);
    }

    // ---- regravar

    private long regravarCampo(CampoProtegido c) {
        long alterados = 0;
        long ultimo = 0;
        while (true) {
            final long de = ultimo;
            List<Object[]> lote = jdbc.query("SELECT id, " + c.cif() + " AS cif" + (c.temIndice() ? ", " + c.idx() + " AS idx" : "")
                    + " FROM " + c.tabela() + " WHERE id > ? AND " + c.cif() + " IS NOT NULL ORDER BY id LIMIT " + LOTE,
                    (rs, n) -> new Object[] {rs.getLong("id"), rs.getString("cif"), c.temIndice() ? rs.getString("idx") : null},
                    de);
            if (lote.isEmpty()) {
                return alterados;
            }
            long[] mudou = {0};
            tx.executeWithoutResult(s -> {
                for (Object[] l : lote) {
                    String cif = (String) l[1];
                    String valor = cifrador.decifrar(cif);
                    String novoIdx = c.temIndice() ? indice(c, valor) : null;
                    boolean cifraAtual = cifrador.usaChaveAtual(cif);
                    boolean indiceAtual = !c.temIndice() || java.util.Objects.equals(l[2], novoIdx);
                    if (cifraAtual && indiceAtual) {
                        continue;
                    }
                    if (c.temIndice()) {
                        jdbc.update("UPDATE " + c.tabela() + " SET " + c.cif() + " = ?, " + c.idx() + " = ? WHERE id = ?",
                                cifraAtual ? cif : cifrador.cifrar(valor), novoIdx, l[0]);
                    } else {
                        jdbc.update("UPDATE " + c.tabela() + " SET " + c.cif() + " = ? WHERE id = ?", cifrador.cifrar(valor),
                                l[0]);
                    }
                    mudou[0]++;
                }
            });
            alterados += mudou[0];
            ultimo = (Long) lote.get(lote.size() - 1)[0];
        }
    }

    // ---- apoio

    private String indice(CampoProtegido c, String valor) {
        return valor == null ? null : cifrador.indice(c.contexto(), c.normalizador().apply(valor));
    }

    private static String leitura(CampoProtegido c) {
        return c.tipo() == Tipo.JSON ? c.claro() + "::text" : c.claro();
    }

    private static String naoVazio(CampoProtegido c) {
        return switch (c.tipo()) {
            case TEXTO -> c.claro() + " <> ''";
            case BASE64 -> "octet_length(" + c.claro() + ") > 0";
            case JSON -> "true";
        };
    }

    private static String valorDe(CampoProtegido c, ResultSet rs) throws java.sql.SQLException {
        if (c.tipo() == Tipo.BASE64) {
            byte[] bytes = rs.getBytes("v");
            return bytes == null ? null : Base64.getEncoder().encodeToString(bytes);
        }
        return rs.getString("v");
    }

    private long total(CampoProtegido c) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM " + c.tabela() + " WHERE " + c.cif() + " IS NOT NULL", Long.class);
        return n == null ? 0 : n;
    }

    private long pendentes(CampoProtegido c) {
        if (!c.temClaro()) {
            return 0;
        }
        Long n = jdbc.queryForObject("SELECT count(*) FROM " + c.tabela() + " WHERE " + c.cif() + " IS NULL AND " + c.claro()
                + " IS NOT NULL AND " + naoVazio(c), Long.class);
        return n == null ? 0 : n;
    }

    private long comOutraChave(CampoProtegido c) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM " + c.tabela() + " WHERE " + c.cif() + " IS NOT NULL AND "
                + c.cif() + " NOT LIKE ?", Long.class, "k" + cifrador.idChave() + ":%");
        return n == null ? 0 : n;
    }

    private int arquivosMigrar() {
        try {
            return arquivos.migrar();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao cifrar os arquivos.");
        }
    }

    private int arquivosEmClaro() {
        try {
            return arquivos.situacao().emClaro();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler a pasta de arquivos.");
        }
    }

    private int arquivosOutraChave() {
        try {
            return arquivos.situacao().comOutraChave();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler a pasta de arquivos.");
        }
    }

    /** Uma execução por vez: trava consultiva de sessão do PostgreSQL, numa conexão própria. */
    private Relatorio comTrava(String comando, java.util.function.Supplier<Relatorio> trabalho) {
        try (Connection con = dataSource.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT pg_try_advisory_lock(?)")) {
                ps.setLong(1, TRAVA);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getBoolean(1)) {
                        throw new IllegalStateException("Outra execução da proteção de dados está em andamento.");
                    }
                }
            }
            try {
                return trabalho.get();
            } finally {
                try (PreparedStatement ps = con.prepareStatement("SELECT pg_advisory_unlock(?)")) {
                    ps.setLong(1, TRAVA);
                    ps.execute();
                }
            }
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("Falha ao obter a trava da execução (" + comando + ").");
        }
    }
}
