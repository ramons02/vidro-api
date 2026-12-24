package br.com.artevidros.core.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Canário (FR-011): a API só sobe com a chave certa e recusa a errada sem gravar dado ilegível. */
class CanarioTest {
    static final String CHAVE = "chave-de-teste-com-mais-de-trinta-e-dois-caracteres";
    static final String OUTRA = "outra-chave-de-teste-com-mais-de-trinta-e-dois-car";
    private static final PostgreSQLContainer BANCO = new PostgreSQLContainer("postgres:17-alpine");

    static {
        BANCO.start();
    }

    private JdbcTemplate jdbc;

    @BeforeEach
    void esquema() {
        jdbc = new JdbcTemplate(new DriverManagerDataSource(BANCO.getJdbcUrl(), BANCO.getUsername(), BANCO.getPassword()));
        jdbc.execute("DROP TABLE IF EXISTS lgpd_controle");
        jdbc.execute("CREATE TABLE lgpd_controle (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, ativo BOOLEAN NOT NULL"
                + " DEFAULT true, unico BOOLEAN NOT NULL DEFAULT true UNIQUE, canario TEXT, fase VARCHAR(20) NOT NULL"
                + " DEFAULT 'EXPANDIDO', verificado_em TIMESTAMPTZ)");
        jdbc.update("INSERT INTO lgpd_controle DEFAULT VALUES");
    }

    private VerificadorChave verificador(String chave, String anterior) {
        return new VerificadorChave(new CifradorCampo(chave, anterior), jdbc, "");
    }

    @Test
    void primeiraSubidaGravaOCanarioCifrado() {
        verificador(CHAVE, "").verificar();
        String gravado = jdbc.queryForObject("SELECT canario FROM lgpd_controle", String.class);
        assertThat(gravado).startsWith("k").doesNotContain("canario");
    }

    @Test
    void sobeComAChaveCerta() {
        verificador(CHAVE, "").verificar();
        verificador(CHAVE, "").verificar();
    }

    @Test
    void recusaComAChaveErrada() {
        verificador(CHAVE, "").verificar();
        assertThatThrownBy(() -> verificador(OUTRA, "").verificar()).isInstanceOf(IllegalStateException.class)
                .hasMessage("A chave de proteção dos dados não confere.");
    }

    @Test
    void trocaDeChaveComAAnteriorContinuaSubindo() {
        verificador(CHAVE, "").verificar();
        verificador(OUTRA, CHAVE).verificar();
    }

    @Test
    void canarioDeOutroTextoNaoConfere() {
        verificador(CHAVE, "").verificar();
        jdbc.update("UPDATE lgpd_controle SET canario = ?", new CifradorCampo(CHAVE, "").cifrar("outro texto"));
        assertThatThrownBy(() -> verificador(CHAVE, "").verificar()).isInstanceOf(IllegalStateException.class)
                .hasMessage("A chave de proteção dos dados não confere.");
    }
}
