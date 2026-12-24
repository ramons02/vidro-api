package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-23 (T010): resumo com 200 orçamentos em tempo folgado no servidor. SC-001. */
class InicioDesempenhoTest extends InicioTesteBase {

    @Test
    void duzentosOrcamentosRespondemEmAteDoisSegundos() throws Exception {
        jdbc.update("INSERT INTO orcamentos (id_local, cliente_id, descricao_cif, status, valor_total)"
                + " SELECT gen_random_uuid(), ?, ?, 'RASCUNHO', g FROM generate_series(1, 200) g", clienteId, cif("Obra"));
        inicio();
        long t0 = System.nanoTime();
        var d = inicio();
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertThat(d.get("indicadores").get("orcamentosAbertos").asInt()).isEqualTo(200);
        assertThat(ms).isLessThan(2000);
    }
}
