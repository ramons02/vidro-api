package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-17 (T018): restrições CHECK e chaves das migrações V17_1 e V17_2 com PostgreSQL real. FR-007 e FR-015. */
class MigracoesTest extends PlanoCorteTesteBase {

    @Test
    void registroInicialTemOsValoresRecomendados() {
        assertThat(jdbc.queryForObject("SELECT comprimento_barra_cm FROM parametros_producao WHERE id = 1", BigDecimal.class))
                .isEqualByComparingTo("600.0");
        assertThat(jdbc.queryForObject("SELECT perda_serra_cm FROM parametros_producao WHERE id = 1", BigDecimal.class))
                .isEqualByComparingTo("0.3");
    }

    @Test
    void soExisteUmRegistro() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO parametros_producao (id) VALUES (2)"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO parametros_producao (id) VALUES (1)"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE parametros_producao SET id = 2")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void barraPrecisaSerMaiorQueZeroEAteMilEDuzentos() {
        for (String v : new String[] {"0", "-1", "1200.1", "5000"}) {
            assertThatThrownBy(() -> jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = ?::numeric", v))
                    .as(v).isInstanceOf(DataIntegrityViolationException.class);
        }
        jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = 1200");
        jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = 0.1");
    }

    @Test
    void serraPrecisaFicarEntreZeroEUm() {
        for (String v : new String[] {"-0.1", "1.1", "5"}) {
            assertThatThrownBy(() -> jdbc.update("UPDATE parametros_producao SET perda_serra_cm = ?::numeric", v))
                    .as(v).isInstanceOf(DataIntegrityViolationException.class);
        }
        jdbc.update("UPDATE parametros_producao SET perda_serra_cm = 0");
        jdbc.update("UPDATE parametros_producao SET perda_serra_cm = 1.0");
    }

    @Test
    void envioExigeOrcamentoEUsuarioExistentes() throws Exception {
        long orcamento = aprovadoReferencia();
        long usuario = jdbc.queryForObject("SELECT id FROM usuarios LIMIT 1", Long.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO envios_plano_corte (orcamento_id, usuario_id) VALUES (?, ?)", 987654L, usuario))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO envios_plano_corte (orcamento_id, usuario_id) VALUES (?, ?)", orcamento, 987654L))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("INSERT INTO envios_plano_corte (orcamento_id, usuario_id) VALUES (?, ?)", orcamento, usuario);
    }
}
