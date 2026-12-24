package br.com.artevidros.privacidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.artevidros.business.privacidade.ComandoLgpd;
import br.com.artevidros.business.privacidade.ProtecaoDados;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** HU-32 (FR-009, SC-003): preencher idempotente e retomável, trava, verificação com divergência e carga de 10.000. */
class MigracaoLgpdTest extends BancoLgpdBase {

    @Test
    void preencherCifraTudoEVerificarDaZeroDivergencia() throws Exception {
        semearEmClaro();
        semearArquivos();
        ProtecaoDados p = protecao(CHAVE_A, "");
        assertThat(p.situacao().fase()).isEqualTo("EXPANDIDO");
        assertThat(p.situacao().pendentesMigracao()).isPositive();

        ProtecaoDados.Relatorio preencher = p.preencher();
        assertThat(preencher.semDivergencia()).isTrue();
        assertThat(p.situacao().fase()).isEqualTo("PREENCHIDO");
        assertThat(p.situacao().pendentesMigracao()).isZero();

        ProtecaoDados.Relatorio verificar = p.verificar();
        assertThat(verificar.semDivergencia()).as(verificar.texto()).isTrue();
        assertThat(p.situacao().fase()).isEqualTo("VERIFICADO");
        assertThat(jdbc.queryForObject("SELECT verificado_em IS NOT NULL FROM lgpd_controle", Boolean.class)).isTrue();

        CifradorCampo c = cifrador(CHAVE_A, "");
        assertThat(c.decifrar(jdbc.queryForObject("SELECT nome_cif FROM clientes", String.class)))
                .isEqualTo("Cliente Sentinela Um");
        assertThat(jdbc.queryForObject("SELECT nome_idx FROM clientes", String.class))
                .isEqualTo(c.indice("cliente.nome", "cliente sentinela um"));
        assertThat(c.decifrar(jdbc.queryForObject("SELECT email_cif FROM usuarios", String.class)))
                .isEqualTo("sentinela.usuario@exemplo.com");
        assertThat(c.decifrar(jdbc.queryForObject("SELECT resposta_cif FROM sincronizacao_operacoes", String.class)))
                .contains("Resposta Sentinela");
        assertThat(java.util.Base64.getDecoder().decode(c.decifrar(
                jdbc.queryForObject("SELECT imagem_cif FROM assinaturas_proposta", String.class))))
                .isEqualTo(PNG.getBytes(StandardCharsets.UTF_8));
        String pdf = new String(Files.readAllBytes(pastaArquivos.resolve("propostas/1.pdf")), StandardCharsets.ISO_8859_1);
        assertThat(pdf).startsWith("AVC1").doesNotContain("Sentinela");
    }

    @Test
    void versaoAnteriorContinuaLendoOClaro() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        assertThat(jdbc.queryForObject("SELECT nome FROM clientes", String.class)).isEqualTo("Cliente Sentinela Um");
        assertThat(jdbc.queryForObject("SELECT email FROM usuarios", String.class)).isEqualTo("sentinela.usuario@exemplo.com");
        assertThat(jdbc.queryForObject("SELECT assinado_por FROM assinaturas_proposta", String.class))
                .isEqualTo("Assinante Sentinela");
    }

    @Test
    void preencherEIdempotenteERetomavel() {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        p.preencher();
        ProtecaoDados.Relatorio segunda = p.preencher();
        assertThat(segunda.linhas()).allSatisfy(l -> assertThat(l.alterados()).isZero());

        String antes = jdbc.queryForObject("SELECT nome_cif FROM clientes", String.class);
        p.preencher();
        assertThat(jdbc.queryForObject("SELECT nome_cif FROM clientes", String.class)).isEqualTo(antes);

        // interrupção: o que ficou sem par cifrado é retomado, sem refazer o resto
        jdbc.update("UPDATE clientes SET nome_cif = NULL, nome_idx = NULL");
        ProtecaoDados.Relatorio retomada = p.preencher();
        assertThat(retomada.linhas().stream().filter(l -> l.campo().equals("clientes.nome_cif")).findFirst().orElseThrow()
                .alterados()).isEqualTo(1);
        assertThat(retomada.linhas().stream().filter(l -> l.campo().equals("usuarios.email_cif")).findFirst().orElseThrow()
                .alterados()).isZero();
        assertThat(p.verificar().semDivergencia()).isTrue();
    }

    @Test
    void valorNuloOuVazioContinuaSemCifrar() {
        semearEmClaro();
        jdbc.update("UPDATE clientes SET email = NULL, endereco = ''");
        ProtecaoDados p = protecao(CHAVE_A, "");
        assertThat(p.preencher().semDivergencia()).isTrue();
        assertThat(jdbc.queryForObject("SELECT email_cif IS NULL AND email_idx IS NULL AND endereco_cif IS NULL FROM clientes",
                Boolean.class)).isTrue();
        assertThat(p.verificar().semDivergencia()).isTrue();
    }

    @Test
    void verificarAcusaDivergenciaProposital() {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        p.preencher();
        assertThat(p.verificar().semDivergencia()).isTrue();

        jdbc.update("UPDATE clientes SET nome = 'Valor Divergente'");
        ProtecaoDados.Relatorio r = p.verificar();
        assertThat(r.semDivergencia()).isFalse();
        assertThat(r.linhas().stream().filter(l -> l.campo().equals("clientes.nome_cif")).findFirst().orElseThrow()
                .divergencias()).isEqualTo(1);
        assertThat(r.texto()).contains("resultado=DIVERGENCIA").doesNotContain("Divergente").doesNotContain("Sentinela");
        assertThat(p.situacao().fase()).isEqualTo("PREENCHIDO");
    }

    @Test
    void indiceDivergenteOuValorAdulteradoSaoDivergencia() {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        p.preencher();
        jdbc.update("UPDATE usuarios SET email_idx = repeat('0', 64)");
        assertThat(p.verificar().semDivergencia()).isFalse();
        p.regravar();
        assertThat(p.verificar().semDivergencia()).isTrue();
        jdbc.update("UPDATE fornecedores SET telefone_cif = 'k00000000:AAAA'");
        assertThat(p.verificar().semDivergencia()).isFalse();
    }

    @Test
    void duasExecucoesAoMesmoTempoSegundaRecusa() throws Exception {
        semearEmClaro();
        try (Connection trava = dataSource.getConnection()) {
            trava.createStatement().execute("SELECT pg_advisory_lock(3203201)");
            assertThatThrownBy(() -> protecao(CHAVE_A, "").preencher()).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Outra execução");
            trava.createStatement().execute("SELECT pg_advisory_unlock(3203201)");
        }
        assertThat(protecao(CHAVE_A, "").preencher().semDivergencia()).isTrue();
    }

    @Test
    void comandoSaiComCodigoEImprimeSoContagens() {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        ComandoLgpd comando = new ComandoLgpd(p, null, "", false);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream saida = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        assertThat(comando.executar("verificar", saida)).isEqualTo(1);
        assertThat(comando.executar("preencher", saida)).isZero();
        assertThat(comando.executar("verificar", saida)).isZero();
        assertThat(comando.executar("regravar", saida)).isZero();
        assertThat(comando.executar("inexistente", saida)).isEqualTo(2);
        String texto = bytes.toString(StandardCharsets.UTF_8);
        assertThat(texto).contains("comando=preencher", "clientes.nome_cif total=1", "resultado=OK");
        for (String s : SENTINELAS) {
            assertThat(texto).doesNotContain(s);
        }
    }

    /** SC-003: 10.000 clientes e carga proporcional nas demais tabelas em até 10 minutos, com zero divergência. */
    @Test
    void cargaDeDezMilClientesMigraEmAteDezMinutos() {
        semearEmClaro();
        jdbc.update("INSERT INTO clientes (nome, nome_busca, telefone, email, endereco, cidade) SELECT 'Cliente ' || g,"
                + " 'cliente ' || g, '3191' || lpad(g::text, 7, '0'), 'c' || g || '@exemplo.com', 'Rua ' || g, 'BH'"
                + " FROM generate_series(1, 10000) g");
        jdbc.update("INSERT INTO orcamentos (id_local, cliente_id, descricao) SELECT gen_random_uuid(), c.id, 'Obra ' || c.id"
                + " FROM clientes c LIMIT 10000");
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento, valor, descricao,"
                + " usuario_id) SELECT o.id, 'RECEITA', 'REALIZADO', current_date, 1, 'Lancamento ' || o.id,"
                + " (SELECT min(id) FROM usuarios) FROM orcamentos o");
        ProtecaoDados p = protecao(CHAVE_A, "");
        Instant inicio = Instant.now();
        assertThat(p.preencher().semDivergencia()).isTrue();
        ProtecaoDados.Relatorio verificar = p.verificar();
        assertThat(Duration.between(inicio, Instant.now())).isLessThan(Duration.ofMinutes(10));
        assertThat(verificar.semDivergencia()).as(verificar.texto()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes WHERE nome_cif IS NULL", Long.class)).isZero();
    }
}
