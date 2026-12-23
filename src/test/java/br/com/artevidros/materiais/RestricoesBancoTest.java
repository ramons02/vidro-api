package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-06 (T008): o banco recusa sozinho o que a API já recusa. FR-003, FR-004. */
class RestricoesBancoTest extends MaterialTesteBase {

    private void inserir(String nome, String categoria, String unidade, String preco) {
        jdbc.update("INSERT INTO materiais (nome, nome_busca, categoria, unidade, preco) VALUES (?, ?, ?, ?, ?::numeric)",
                nome, nome.toLowerCase(), categoria, unidade, preco);
    }

    @Test
    void recusaCategoriaEUnidadeIncompativeis() {
        assertThatThrownBy(() -> inserir("a", "VIDRO", "UN", "1")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("b", "FERRAGEM", "M2", "1")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("c", "OUTRA", "UN", "1")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("d", "VIDRO", "METRO", "1")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void recusaPrecoForaDoLimite() {
        assertThatThrownBy(() -> inserir("e", "VIDRO", "M2", "0")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("f", "VIDRO", "M2", "-1")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("g", "VIDRO", "M2", "1000000")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void recusaNomeVazioEAceitaOsLimitesDoPreco() {
        assertThatThrownBy(() -> inserir("   ", "VIDRO", "M2", "1")).isInstanceOf(DataIntegrityViolationException.class);
        inserir("h", "VIDRO", "M2", "0.01");
        inserir("i", "PERFIL", "BARRA", "999999.99");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isEqualTo(2);
    }
}
