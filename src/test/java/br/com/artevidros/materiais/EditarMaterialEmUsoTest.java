package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.materiais.VinculoMaterialVerificador;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

/** HU-06 (T010): material em uso só muda nome e preço. FR-011. */
class EditarMaterialEmUsoTest extends MaterialTesteBase {
    @MockitoBean(name = "vinculoMaterialOrcamentos")
    VinculoMaterialVerificador verificador;

    @Test
    void emUsoPermiteNomeEPrecoMasNaoCategoriaNemUnidade() throws Exception {
        long id = cadastrar("Ferragem A", "FERRAGEM", "UN", "10").get("id").asLong();
        when(verificador.emUso(id)).thenReturn(true);
        assertThat(corpo(chamar(get("/api/materiais/" + id))).get("dados").get("emUso").asBoolean()).isTrue();

        MvcResult ok = chamarJson(put("/api/materiais/" + id), corpo("Ferragem B", "FERRAGEM", "UN", "12.5"));
        assertThat(status(ok)).isEqualTo(200);
        assertThat(corpo(ok).get("dados").get("preco").asString()).isEqualTo("12.50");

        String msg = "Material em uso: só o nome e o preço podem ser alterados.";
        MvcResult unidade = chamarJson(put("/api/materiais/" + id), corpo("Ferragem B", "FERRAGEM", "KIT", "12.5"));
        assertThat(status(unidade)).isEqualTo(422);
        assertThat(corpo(unidade).get("mensagem").asString()).isEqualTo(msg);
        MvcResult categoria = chamarJson(put("/api/materiais/" + id), corpo("Ferragem B", "PERFIL", "UN", "12.5"));
        assertThat(status(categoria)).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT unidade FROM materiais WHERE id = ?", String.class, id)).isEqualTo("UN");
    }

    @Test
    void semUsoPermiteTrocarCategoriaEUnidade() throws Exception {
        long id = cadastrar("Ferragem A", "FERRAGEM", "UN", "10").get("id").asLong();
        MvcResult r = chamarJson(put("/api/materiais/" + id), corpo("Ferragem A", "PERFIL", "BARRA", "10"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("categoria").asString()).isEqualTo("PERFIL");
    }
}
