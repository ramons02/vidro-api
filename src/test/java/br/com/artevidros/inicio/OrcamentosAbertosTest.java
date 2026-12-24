package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-23 (T002): Rascunho e Enviado contam; Aprovado, Recusado e inativos não. FR-003, CA-1, SC-002. */
class OrcamentosAbertosTest extends InicioTesteBase {

    @Test
    void contaRascunhoEEnviado() throws Exception {
        orc("RASCUNHO", "10.00", null, null);
        orc("RASCUNHO", "10.00", null, null);
        orc("ENVIADO", "10.00", null, null);
        aprovadoEm("10.00", "2026-12-05T12:00:00-03:00");
        orc("RECUSADO", "10.00", "2026-12-05T12:00:00-03:00", null);
        assertThat(indicadores().get("orcamentosAbertos").asInt()).isEqualTo(3);
    }

    @Test
    void inativoNaoConta() throws Exception {
        long id = orc("ENVIADO", "10.00", null, null);
        orc("RASCUNHO", "10.00", null, null);
        jdbc.update("UPDATE orcamentos SET ativo = false WHERE id = ?", id);
        assertThat(indicadores().get("orcamentosAbertos").asInt()).isEqualTo(1);
    }
}
