package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import br.com.artevidros.business.materiais.VinculoMaterialVerificador;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

/** HU-06 (T014): remoção definitiva só sem uso. FR-007, FR-008, SC-005, CA-5. */
class RemoverMaterialTest extends MaterialTesteBase {
    private static final String MSG_USO = "Este material está em uso e não pode ser removido. Você pode inativá-lo.";

    @MockitoBean(name = "vinculoMaterialOrcamentos")
    VinculoMaterialVerificador verificador;

    @AfterEach
    void limpar() {
        jdbc.execute("DROP TABLE IF EXISTS uso_simulado");
    }

    @Test
    void semUsoApagaDeFato() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        MvcResult r = chamar(delete("/api/materiais/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Material removido.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isZero();
    }

    @Test
    void emUsoPeloVerificadorRecusaComConflito() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        when(verificador.emUso(id)).thenReturn(true);
        MvcResult r = chamar(delete("/api/materiais/" + id));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_USO);
        assertThat(corpo(r).get("dados").get("podeInativar").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isEqualTo(1);
    }

    @Test
    void violacaoDeChaveEstrangeiraTambemVira409() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        jdbc.execute("CREATE TABLE uso_simulado (material_id BIGINT REFERENCES materiais (id))");
        jdbc.update("INSERT INTO uso_simulado VALUES (?)", id);
        MvcResult r = chamar(delete("/api/materiais/" + id));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_USO);
        assertThat(corpo(r).get("dados").get("podeInativar").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isEqualTo(1);
    }

    @Test
    void inexistenteDevolve404() throws Exception {
        MvcResult r = chamar(delete("/api/materiais/999999"));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Material não encontrado.");
    }
}
