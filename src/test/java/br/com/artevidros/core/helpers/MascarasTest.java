package br.com.artevidros.core.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-32 (FR-007): máscaras de telefone, e-mail e documento. */
class MascarasTest {
    @Test
    void telefone() {
        assertThat(Mascaras.telefone("11987654321")).isEqualTo("(11) *****-4321");
        assertThat(Mascaras.telefone("1133334321")).isEqualTo("(11) ****-4321");
        assertThat(Mascaras.telefone(null)).isNull();
        assertThat(Mascaras.telefone("")).isNull();
        assertThat(Mascaras.telefone("123")).isEqualTo("***");
    }

    @Test
    void email() {
        assertThat(Mascaras.email("ana@dominio.com")).isEqualTo("a***@dominio.com");
        assertThat(Mascaras.email("a@x.com")).isEqualTo("a***@x.com");
        assertThat(Mascaras.email(null)).isNull();
        assertThat(Mascaras.email("sem-arroba")).isEqualTo("s***");
    }

    @Test
    void documento() {
        assertThat(Mascaras.documento("12345678909")).isEqualTo("***.456.789-**");
        assertThat(Mascaras.documento("12ABC3450001" + "35")).isEqualTo("**.ABC.345/****-35");
        assertThat(Mascaras.documento(null)).isNull();
        assertThat(Mascaras.documento("1234")).isEqualTo("****");
    }
}
