package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-23 (T004): no máximo 4, por última alteração e número, com os campos exibidos. FR-006, FR-017, CA-3. */
class UltimosOrcamentosTest extends InicioTesteBase {

    @Test
    void trazNoMaximoQuatroPorAlteracaoDecrescente() throws Exception {
        long o1 = orc("RASCUNHO", "10.00", null, "2026-12-01T10:00:00-03:00");
        long o2 = orc("ENVIADO", "20.00", null, "2026-12-02T10:00:00-03:00");
        long o3 = orc("RASCUNHO", "30.00", null, "2026-12-03T10:00:00-03:00");
        long o4 = orc("RASCUNHO", "40.00", null, "2026-12-04T10:00:00-03:00");
        long o5 = orc("RASCUNHO", "50.00", null, "2026-12-05T10:00:00-03:00");
        JsonNode l = inicio().get("ultimosOrcamentos");
        assertThat(l).hasSize(4);
        assertThat(l.get(0).get("id").asLong()).isEqualTo(o5);
        assertThat(l.get(1).get("id").asLong()).isEqualTo(o4);
        assertThat(l.get(2).get("id").asLong()).isEqualTo(o3);
        assertThat(l.get(3).get("id").asLong()).isEqualTo(o2);
        assertThat(o1).isNotEqualTo(o2);
    }

    @Test
    void empateDesempataPeloNumeroDecrescente() throws Exception {
        long a = orc("RASCUNHO", "10.00", null, "2026-12-01T10:00:00-03:00");
        long b = orc("RASCUNHO", "10.00", null, "2026-12-01T10:00:00-03:00");
        JsonNode l = inicio().get("ultimosOrcamentos");
        assertThat(l.get(0).get("id").asLong()).isEqualTo(b);
        assertThat(l.get(1).get("id").asLong()).isEqualTo(a);
    }

    @Test
    void trazOsCamposExibidosEIgnoraInativos() throws Exception {
        long id = orc("APROVADO", "1850.00", "2026-12-05T12:00:00-03:00", "2026-12-05T12:00:00-03:00");
        long inativo = orc("RASCUNHO", "5.00", null, "2026-12-06T12:00:00-03:00");
        jdbc.update("UPDATE orcamentos SET ativo = false WHERE id = ?", inativo);
        int numero = jdbc.queryForObject("SELECT numero FROM orcamentos WHERE id = ?", Integer.class, id);
        JsonNode l = inicio().get("ultimosOrcamentos");
        assertThat(l).hasSize(1);
        JsonNode o = l.get(0);
        assertThat(o.get("numeroFormatado").asString()).isEqualTo(String.format("#%04d", numero));
        assertThat(o.get("clienteNome").asString()).isEqualTo("Maria Fernandes");
        assertThat(o.get("descricao").asString()).isEqualTo("Obra APROVADO");
        assertThat(o.get("status").asString()).isEqualTo("APROVADO");
        assertThat(o.get("valorTotal").asString()).isEqualTo("1850.00");
    }
}
