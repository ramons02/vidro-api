package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-06 (T009): alteração de preço. FR-005 e FR-011, CA-3. */
class AlterarPrecoTest extends MaterialTesteBase {

    private OffsetDateTime precoAtualizadoEm(long id) {
        return jdbc.queryForObject("SELECT preco_atualizado_em FROM materiais WHERE id = ?", OffsetDateTime.class, id);
    }

    @Test
    void novoPrecoAtualizaOValorEADataDoPreco() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        jdbc.update("UPDATE materiais SET preco_atualizado_em = now() - interval '1 day' WHERE id = ?", id);
        OffsetDateTime antes = precoAtualizadoEm(id);
        MvcResult r = chamarJson(put("/api/materiais/" + id), corpo("Vidro A", "VIDRO", "M2", "395.50"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Material atualizado.");
        assertThat(corpo(r).get("dados").get("preco").asString()).isEqualTo("395.50");
        assertThat(precoAtualizadoEm(id)).isAfter(antes);
    }

    @Test
    void mesmoPrecoNaoMudaADataDoPreco() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        jdbc.update("UPDATE materiais SET preco_atualizado_em = now() - interval '1 day' WHERE id = ?", id);
        OffsetDateTime antes = precoAtualizadoEm(id);
        MvcResult r = chamarJson(put("/api/materiais/" + id), corpo("Vidro Renomeado", "VIDRO", "M2", "380"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("nome").asString()).isEqualTo("Vidro Renomeado");
        assertThat(precoAtualizadoEm(id)).isEqualTo(antes);
        assertThat(jdbc.queryForObject("SELECT nome_busca FROM materiais WHERE id = ?", String.class, id))
                .isEqualTo("vidro renomeado");
    }

    @Test
    void edicaoTemAsMesmasValidacoesEDevolve404() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        MvcResult ruim = chamarJson(put("/api/materiais/" + id), corpo("Vidro A", "VIDRO", "M2", "380.001"));
        assertThat(status(ruim)).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT preco FROM materiais WHERE id = ?", java.math.BigDecimal.class, id))
                .isEqualByComparingTo("380.00");
        MvcResult nao = chamarJson(put("/api/materiais/999999"), corpo("A", "VIDRO", "M2", "1"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Material não encontrado.");
    }

    @Test
    void renomearParaNomeDeOutroMaterialDevolve422() throws Exception {
        cadastrarVidro("Vidro A", "1");
        long outro = cadastrarVidro("Vidro B", "1");
        MvcResult r = chamarJson(put("/api/materiais/" + outro), corpo("vidro a", "VIDRO", "M2", "1"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Já existe um material com esse nome, talvez inativo.");
    }

    @Test
    void manterOProprioNomeNaoContaComoRepetido() throws Exception {
        long id = cadastrarVidro("Vidro A", "1");
        assertThat(status(chamarJson(put("/api/materiais/" + id), corpo("VIDRO A", "VIDRO", "M2", "2")))).isEqualTo(200);
    }
}
