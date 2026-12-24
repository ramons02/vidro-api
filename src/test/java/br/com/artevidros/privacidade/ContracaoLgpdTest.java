package br.com.artevidros.privacidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.artevidros.business.privacidade.ProtecaoDados;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * HU-32 (versão final, FR-005, SC-001): a contração V34_6 está em db/migration. Em banco vazio (produção nova) roda sozinha,
 * sem a fase VERIFICADO, e deixa só colunas cifradas. Em banco com dado em claro se recusa a rodar sem verificação, e só
 * segue no caminho legado (preencher e verificar sem divergência) depois de VERIFICADO.
 */
class ContracaoLgpdTest extends BancoLgpdBase {
    private static final List<String> CLARO = List.of("clientes.nome", "clientes.nome_busca", "clientes.telefone",
            "clientes.email", "clientes.endereco", "usuarios.email", "fornecedores.telefone", "fornecedores.whatsapp",
            "agendamentos.endereco", "agendamentos.observacao", "contratos.contratante_nome",
            "contratos.contratante_complemento", "contratos.texto", "recibos.cliente_nome", "recibos.referencia",
            "assinaturas_proposta.assinado_por", "assinaturas_proposta.ip", "assinaturas_proposta.aparelho",
            "assinaturas_proposta.imagem_png", "entregas_obra.assinatura_png", "orcamentos.descricao",
            "lancamentos_financeiros.descricao", "vendas_externas.descricao", "sincronizacao_operacoes.resposta");

    private List<String> colunasEmClaroQueRestam() {
        List<String> existentes = jdbc.queryForList("SELECT table_name || '.' || column_name FROM information_schema.columns"
                + " WHERE table_schema = 'public'", String.class);
        return CLARO.stream().filter(existentes::contains).toList();
    }

    @Test
    void aContracaoEstaEmMigrationEOFlywayAAplica() {
        migrarTudo();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE version = '34.6' AND success",
                Long.class)).isEqualTo(1);
        assertThat(new org.springframework.core.io.ClassPathResource("db/contracao").exists()).isFalse();
    }

    @Test
    void bancoVazioContraiSemExigirVerificado() {
        assertThat(jdbc.queryForObject("SELECT fase FROM lgpd_controle", String.class)).isEqualTo("EXPANDIDO");
        migrarTudo();
        assertThat(jdbc.queryForObject("SELECT fase FROM lgpd_controle", String.class)).isEqualTo("CONTRAIDO");
        assertThat(colunasEmClaroQueRestam()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_name = 'clientes'"
                + " AND column_name IN ('nome_cif', 'telefone_cif', 'email_cif', 'endereco_cif')", Long.class)).isEqualTo(4);
        ProtecaoDados p = protecao(CHAVE_A, "");
        assertThat(p.verificar().semDivergencia()).isTrue();
        assertThat(p.situacao().fase()).isEqualTo("CONTRAIDO");
    }

    @Test
    void bancoComDadoEmClaroRecusaARodarEMantemOsDados() {
        semearEmClaro();
        assertThatThrownBy(this::migrarTudo).hasMessageContaining("Contracao recusada");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes WHERE nome = 'Cliente Sentinela Um'", Long.class))
                .isEqualTo(1);
    }

    @Test
    void contracaoRecusadaSemVerificacaoMesmoComPreenchimento() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        jdbc.update("UPDATE lgpd_controle SET fase = 'PREENCHIDO'");
        assertThatThrownBy(this::migrarTudo).hasMessageContaining("Contracao recusada");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes WHERE nome = 'Cliente Sentinela Um'", Long.class))
                .isEqualTo(1);
    }

    @Test
    void contracaoRecusadaQuandoHaLinhaEmClaroSemParCifrado() {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        p.preencher();
        assertThat(p.verificar().semDivergencia()).isTrue();
        jdbc.update("INSERT INTO fornecedores (nome, telefone) VALUES ('Forn Tardio', '3133335555')");
        assertThatThrownBy(this::migrarTudo).hasMessageContaining("sem o par cifrado");
    }

    @Test
    void antesDaContracaoOBancoLegadoAindaTemOClaro() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        assertThat(achadosEmClaro(SENTINELAS)).isNotEmpty();
    }

    @Test
    void caminhoLegadoVerificadoContraiENadaEmClaroResta() {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        p.preencher();
        assertThat(p.verificar().semDivergencia()).isTrue();

        migrarTudo();

        assertThat(achadosEmClaro(SENTINELAS)).isEmpty();
        assertThat(colunasEmClaroQueRestam()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT fase FROM lgpd_controle", String.class)).isEqualTo("CONTRAIDO");
        CifradorCampo c = cifrador(CHAVE_A, "");
        assertThat(c.decifrar(jdbc.queryForObject("SELECT nome_cif FROM clientes", String.class)))
                .isEqualTo("Cliente Sentinela Um");
        assertThat(c.decifrar(jdbc.queryForObject("SELECT email_cif FROM usuarios", String.class)))
                .isEqualTo("sentinela.usuario@exemplo.com");
        ProtecaoDados depois = protecao(CHAVE_A, "");
        assertThat(depois.verificar().semDivergencia()).isTrue();
        assertThat(depois.situacao().fase()).isEqualTo("CONTRAIDO");
        assertThat(depois.regravar().semDivergencia()).isTrue();
        // o gatilho da assinatura continua barrando DELETE e mudança fora dos dados pessoais
        assertThatThrownBy(() -> jdbc.update("DELETE FROM assinaturas_proposta")).hasMessageContaining("não pode ser alterada");
        assertThatThrownBy(() -> jdbc.update("UPDATE assinaturas_proposta SET documento_hash = repeat('z', 64)"))
                .hasMessageContaining("não pode ser alterada");
        jdbc.update("UPDATE assinaturas_proposta SET assinado_por_cif = assinado_por_cif");
    }
}
