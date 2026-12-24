package br.com.artevidros.privacidade;

import br.com.artevidros.business.privacidade.ProtecaoDados;
import br.com.artevidros.business.propostas.ArmazenamentoArquivos;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Banco novo por teste, só até a V34_5 (estado "em claro" de um banco legado, como antes da versão final da HU-32), para
 * ensaiar preencher, verificar, regravar e a contração (V34_6, aplicada por {@link #migrarTudo()}). Os dados são sentinelas fictícias.
 */
public abstract class BancoLgpdBase {
    protected static final String CHAVE_A = "chave-a-de-teste-com-mais-de-trinta-e-dois-caracteres";
    protected static final String CHAVE_B = "chave-b-de-teste-com-mais-de-trinta-e-dois-caracteres";
    private static final PostgreSQLContainer BANCO = new PostgreSQLContainer("postgres:17-alpine");

    static {
        BANCO.start();
    }

    /** Valores que nunca podem aparecer em claro depois da contração, e a imagem em bytes (procurada em hexadecimal). */
    protected static final List<String> SENTINELAS = List.of("sentinela.usuario@exemplo.com", "Cliente Sentinela Um",
            "31911110001", "sentinela.um@exemplo.com", "Rua Sentinela 1", "Forn Telefone 3133334444", "31999990000",
            "Endereco Agenda Sentinela", "Obs Sentinela", "Contratante Sentinela", "Complemento Sentinela",
            "Texto Contrato Sentinela", "Cliente Recibo Sentinela", "Referencia Sentinela", "Assinante Sentinela",
            "203.0.113.9", "Aparelho Sentinela", "Descricao Sentinela Orc", "Lanc Sentinela", "Venda Sentinela",
            "Resposta Sentinela", "52998224725");
    protected static final String PNG = "SENT-PNG-ASSINATURA";
    protected static final String PNG_ENTREGA = "SENT-PNG-ENTREGA";

    @TempDir
    protected Path pastaArquivos;

    protected DataSource dataSource;
    protected JdbcTemplate jdbc;
    private Flyway flyway;

    @BeforeEach
    void bancoNovo() {
        DriverManagerDataSource ds = new DriverManagerDataSource(BANCO.getJdbcUrl(), BANCO.getUsername(),
                BANCO.getPassword());
        dataSource = ds;
        jdbc = new JdbcTemplate(ds);
        flyway = Flyway.configure().dataSource(ds).locations("classpath:db/migration").cleanDisabled(false)
                .target("34.5").load();
        flyway.clean();
        flyway.migrate();
    }

    /** Aplica as migrações que faltam (a contração V34_6 e as seguintes), como a subida da versão final. */
    protected void migrarTudo() {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
    }

    protected ProtecaoDados protecao(String chave, String anterior) {
        CifradorCampo c = new CifradorCampo(chave, anterior);
        return new ProtecaoDados(jdbc, c, new ArmazenamentoArquivos(pastaArquivos.toString(), c), dataSource,
                new DataSourceTransactionManager(dataSource));
    }

    protected CifradorCampo cifrador(String chave, String anterior) {
        return new CifradorCampo(chave, anterior);
    }

    /** Estado anterior à HU-32: tudo em claro, exceto o que a HU-30 já cifrava (documento, número, bairro, CEP, vidraçaria). */
    protected void semearEmClaro() {
        CifradorCampo a = cifrador(CHAVE_A, "");
        jdbc.update("INSERT INTO usuarios (nome, email, senha_hash) VALUES ('Admin', 'sentinela.usuario@exemplo.com', 'x')");
        long usuario = jdbc.queryForObject("SELECT id FROM usuarios", Long.class);
        jdbc.update("INSERT INTO clientes (nome, nome_busca, telefone, email, endereco, cidade, documento, documento_idx,"
                + " numero, bairro, uf, cep) VALUES ('Cliente Sentinela Um', 'cliente sentinela um', '31911110001',"
                + " 'sentinela.um@exemplo.com', 'Rua Sentinela 1', 'Belo Horizonte', ?, ?, ?, ?, 'MG', ?)",
                a.cifrar("52998224725"), a.indice("cliente.documento", "52998224725"), a.cifrar("10"),
                a.cifrar("Bairro Sentinela"), a.cifrar("30123456"));
        long cliente = jdbc.queryForObject("SELECT id FROM clientes", Long.class);
        jdbc.update("INSERT INTO fornecedores (nome, telefone, whatsapp) VALUES ('Fornecedor Exemplo', '3133334444',"
                + " '31999990000')");
        long orc1 = orcamento(cliente, usuario, "Descricao Sentinela Orc");
        long orc2 = orcamento(cliente, usuario, "Outra descricao comum");
        jdbc.update("INSERT INTO agendamentos (tipo, cliente_id, data, hora, endereco, observacao, usuario_id)"
                + " VALUES ('MEDICAO', ?, current_date, '09:00', 'Endereco Agenda Sentinela', 'Obs Sentinela', ?)",
                cliente, usuario);
        jdbc.update("INSERT INTO contratos (orcamento_id, modelo_id, numero_orcamento, contratante_nome,"
                + " contratante_complemento, titulo, texto, valor_total, entrada_percentual, valor_entrada,"
                + " prazo_dias_uteis, garantia_meses, usuario_id) VALUES (?, (SELECT min(id) FROM modelos_contrato), '1',"
                + " 'Contratante Sentinela', 'Complemento Sentinela', 'Titulo', 'Texto Contrato Sentinela', 10, 10, 1, 1,"
                + " 1, ?)", orc1, usuario);
        jdbc.update("INSERT INTO recibos (orcamento_id, numero_orcamento, cliente_nome, valor, referencia,"
                + " data_recebimento, usuario_id) VALUES (?, '1', 'Cliente Recibo Sentinela', 1, 'Referencia Sentinela',"
                + " current_date, ?)", orc1, usuario);
        jdbc.update("INSERT INTO assinaturas_proposta (orcamento_id, imagem_png, imagem_sha256, documento_hash,"
                + " assinado_por, ip, aparelho, codigo_verificacao) VALUES (?, ?, repeat('a', 64), repeat('b', 64),"
                + " 'Assinante Sentinela', '203.0.113.9', 'Aparelho Sentinela', 'AAAABBBBCCCCDDDD')", orc1,
                PNG.getBytes(StandardCharsets.UTF_8));
        jdbc.update("INSERT INTO entregas_obra (orcamento_id, assinatura_png, usuario_id) VALUES (?, ?, ?)", orc2,
                PNG_ENTREGA.getBytes(StandardCharsets.UTF_8), usuario);
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento, valor,"
                + " descricao, usuario_id) VALUES (?, 'RECEITA', 'REALIZADO', current_date, 5, 'Lanc Sentinela', ?)",
                orc1, usuario);
        jdbc.update("INSERT INTO vendas_externas (data_venda, valor, descricao, usuario_id) VALUES (current_date, 7,"
                + " 'Venda Sentinela', ?)", usuario);
        jdbc.update("INSERT INTO sincronizacao_operacoes (chave, dispositivo_id, tipo, resultado, editado_em, resposta)"
                + " VALUES (gen_random_uuid(), gen_random_uuid(), 'CRIAR_CLIENTE', 'APLICADA', now(),"
                + " '{\"nome\":\"Resposta Sentinela\"}'::jsonb)");
        jdbc.update("INSERT INTO dados_vidracaria (nome, cnpj, logradouro, numero, bairro, cidade, uf, cep, telefone, email)"
                + " VALUES ('Vidracaria', ?, ?, ?, ?, 'Belo Horizonte', 'MG', ?, ?, ?)", a.cifrar("11222333000181"),
                a.cifrar("Rua da Loja"), a.cifrar("1"), a.cifrar("Centro"), a.cifrar("30000000"), a.cifrar("3133334444"),
                a.cifrar("loja@exemplo.com"));
    }

    private long orcamento(long cliente, long usuario, String descricao) {
        return jdbc.queryForObject("INSERT INTO orcamentos (id_local, cliente_id, descricao, status, congelado_em,"
                + " enviado_em, valido_ate, decidido_em, decidido_por) VALUES (gen_random_uuid(), ?, ?, 'APROVADO', now(),"
                + " now(), current_date + 10, now(), ?) RETURNING id", Long.class, cliente, descricao, usuario);
    }

    /** Arquivos de teste na pasta: um PDF de proposta e uma foto, ambos em claro como antes da HU-32. */
    protected void semearArquivos() throws Exception {
        Files.createDirectories(pastaArquivos.resolve("propostas"));
        Files.write(pastaArquivos.resolve("propostas/1.pdf"), "%PDF-1.7 Arquivo Sentinela".getBytes(StandardCharsets.UTF_8));
        Files.write(pastaArquivos.resolve("propostas/foto.jpg"), "JPEG Foto Sentinela".getBytes(StandardCharsets.UTF_8));
    }

    /** Linhas do banco inteiro (tabela por tabela, linha em texto) onde algum valor sentinela aparece em claro. */
    protected List<String> achadosEmClaro(List<String> valores) {
        List<String> hexadecimais = new ArrayList<>();
        for (String bytes : List.of(PNG, PNG_ENTREGA)) {
            hexadecimais.add(HexFormat.of().formatHex(bytes.getBytes(StandardCharsets.UTF_8)));
        }
        List<String> achados = new ArrayList<>();
        List<String> tabelas = jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema ="
                + " 'public' AND table_type = 'BASE TABLE' AND table_name <> 'flyway_schema_history'", String.class);
        for (String tabela : tabelas) {
            for (String linha : jdbc.queryForList("SELECT t::text FROM " + tabela + " t", String.class)) {
                for (String v : valores) {
                    if (linha.contains(v)) {
                        achados.add(tabela + " contem um valor sentinela");
                    }
                }
                for (String hex : hexadecimais) {
                    if (linha.contains(hex)) {
                        achados.add(tabela + " contem imagem em claro");
                    }
                }
            }
        }
        return achados;
    }
}
