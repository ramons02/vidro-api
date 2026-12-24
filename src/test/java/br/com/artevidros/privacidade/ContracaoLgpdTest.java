package br.com.artevidros.privacidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.artevidros.business.privacidade.ProtecaoDados;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

/**
 * HU-32 (FR-005, SC-001, T024): a contração (V34_9, fora de db/migration) só roda depois de VERIFICADO e deixa o banco sem
 * nenhum valor sentinela em claro. O script nunca é aplicado pelo Flyway.
 */
class ContracaoLgpdTest extends BancoLgpdBase {
    private static final String SCRIPT = "db/contracao/V34_9__contrair_dados_pessoais_em_claro.sql";

    private void contrair() throws Exception {
        jdbc.execute(StreamUtils.copyToString(new ClassPathResource(SCRIPT).getInputStream(), StandardCharsets.UTF_8));
    }

    @Test
    void oFlywayNaoAplicaAContracao() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE version = '34.9'", Long.class))
                .isZero();
        assertThat(new ClassPathResource("db/migration/V34_9__contrair_dados_pessoais_em_claro.sql").exists()).isFalse();
    }

    @Test
    void antesDaContracaoOBancoAindaTemOClaro() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        assertThat(achadosEmClaro(SENTINELAS)).isNotEmpty();
    }

    @Test
    void contracaoRecusadaSemVerificacao() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        jdbc.update("UPDATE lgpd_controle SET fase = 'PREENCHIDO'");
        assertThatThrownBy(this::contrair).hasMessageContaining("Contracao recusada");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes WHERE nome = 'Cliente Sentinela Um'", Long.class))
                .isEqualTo(1);
    }

    @Test
    void depoisDaContracaoNadaEmClaroResta() throws Exception {
        semearEmClaro();
        ProtecaoDados p = protecao(CHAVE_A, "");
        p.preencher();
        assertThat(p.verificar().semDivergencia()).isTrue();

        contrair();

        assertThat(achadosEmClaro(SENTINELAS)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT fase FROM lgpd_controle", String.class)).isEqualTo("CONTRAIDO");
        // as colunas cifradas passaram a ter o nome original e continuam legíveis e verificáveis
        CifradorCampo c = cifrador(CHAVE_A, "");
        assertThat(c.decifrar(jdbc.queryForObject("SELECT nome FROM clientes", String.class))).isEqualTo("Cliente Sentinela Um");
        assertThat(c.decifrar(jdbc.queryForObject("SELECT email FROM usuarios", String.class)))
                .isEqualTo("sentinela.usuario@exemplo.com");
        ProtecaoDados depois = protecao(CHAVE_A, "");
        assertThat(depois.verificar().semDivergencia()).isTrue();
        assertThat(depois.situacao().fase()).isEqualTo("CONTRAIDO");
        assertThat(depois.regravar().semDivergencia()).isTrue();
        // o gatilho da assinatura continua barrando DELETE e mudança fora dos dados pessoais
        assertThatThrownBy(() -> jdbc.update("DELETE FROM assinaturas_proposta")).hasMessageContaining("não pode ser alterada");
        assertThatThrownBy(() -> jdbc.update("UPDATE assinaturas_proposta SET documento_hash = repeat('z', 64)"))
                .hasMessageContaining("não pode ser alterada");
        jdbc.update("UPDATE assinaturas_proposta SET assinado_por = 'x'");
    }
}
