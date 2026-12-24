package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-18 (T009): a entrega registrada define a obra como concluída para consulta (HU-19 e HU-23). FR-008. */
class ObraConcluidaTest extends GuiaObraTesteBase {
    private static final String CONSULTA_CONCLUIDA = "SELECT count(*) FROM entregas_obra WHERE orcamento_id = ?";

    @Test
    void semEntregaAObraNaoEstaConcluida() throws Exception {
        long id = comEsquadria();
        guia(id);
        assertThat(jdbc.queryForObject(CONSULTA_CONCLUIDA, Integer.class, id)).isZero();
    }

    @Test
    void comEntregaAObraFicaConcluidaSemAlterarOOrcamento() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        entregarBruto(id);
        assertThat(jdbc.queryForObject(CONSULTA_CONCLUIDA, Integer.class, id)).isEqualTo(1);
        assertThat(statusDe(id)).isEqualTo("APROVADO");
        assertThat(status(planoBruto(id))).isEqualTo(200);
    }

    @Test
    void entregaDeUmaObraNaoConcluiAsOutras() throws Exception {
        long a = comEsquadria();
        long b = aprovadoReferencia();
        guia(a);
        guia(b);
        concluirTudo(a);
        entregarBruto(a);
        assertThat(jdbc.queryForObject(CONSULTA_CONCLUIDA, Integer.class, b)).isZero();
    }

    private String statusDe(long id) {
        return jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id);
    }
}
