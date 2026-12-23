package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-09 (T008): DELETE. FR-013 e CA-7. */
class TipologiaExclusaoTest extends TipologiaTesteBase {

    @Test
    void propriaEhExcluidaLogicamente() throws Exception {
        long id = inserirPropriaVidro("Para excluir");
        MvcResult r = chamar(delete("/api/tipologias/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Tipologia excluída.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM tipologias WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(status(chamar(get("/api/tipologias/" + id)))).isEqualTo(404);
        assertThat(corpo(chamar(get("/api/tipologias"))).get("dados")).hasSize(12);
    }

    @Test
    void bibliotecaRespondeA422ENadaMuda() throws Exception {
        long id = jdbc.queryForObject("SELECT id FROM tipologias WHERE nome = 'Janela 2 folhas'", Long.class);
        MvcResult r = chamar(delete("/api/tipologias/" + id));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Tipologias da biblioteca não podem ser excluídas.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM tipologias WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void inexistenteOuJaExcluidaResponde404() throws Exception {
        MvcResult r = chamar(delete("/api/tipologias/999999"));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Tipologia não encontrada.");
        long id = inserirPropriaVidro("Duas vezes");
        assertThat(status(chamar(delete("/api/tipologias/" + id)))).isEqualTo(200);
        assertThat(status(chamar(delete("/api/tipologias/" + id)))).isEqualTo(404);
    }

    @Test
    void linhaReferenciadaNaoImpedeExclusaoENadaFisicoEApagado() throws Exception {
        long linha = inserirLinha("Linha Excl", true);
        long id = corpo(cadastrar(corpo("Alu excluir", "ALUMINIO", 2, "JANELA", linha, null, null, true)))
                .get("dados").get("id").asLong();
        assertThat(status(chamar(delete("/api/tipologias/" + id)))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }
}
