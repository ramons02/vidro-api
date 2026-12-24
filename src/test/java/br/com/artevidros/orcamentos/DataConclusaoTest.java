package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-30 (T016): data de conclusão só em orçamento Aprovado, entre a aprovação e hoje, sem alterar valores. FR-011, CA-9, CA-10. */
class DataConclusaoTest extends AcompanhamentoTesteBase {
    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    private MvcResult concluir(long id, String corpo) throws Exception {
        return chamarJson(put("/api/orcamentos/" + id + "/conclusao"), corpo);
    }

    private long aprovado() throws Exception {
        long id = enviadoDe("Cliente Obra", "Box");
        assertThat(status(aprovarBruto(id))).isEqualTo(200);
        return id;
    }

    @Test
    void gravaCorrigeEApagaSemMexerNosValores() throws Exception {
        long id = aprovado();
        String totalAntes = jdbc.queryForObject("SELECT valor_total::text FROM orcamentos WHERE id = ?", String.class, id);
        int versaoAntes = jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id);
        MvcResult r = concluir(id, "{\"dataConclusao\":\"" + HOJE + "\"}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Data de conclusão salva.");
        assertThat(corpo(r).get("dados").get("dataConclusao").asString()).isEqualTo(HOJE.toString());
        assertThat(jdbc.queryForObject("SELECT valor_total::text FROM orcamentos WHERE id = ?", String.class, id))
                .isEqualTo(totalAntes);
        assertThat(jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id)).isEqualTo(versaoAntes);
        // correção e remoção
        assertThat(status(concluir(id, "{\"dataConclusao\":\"" + HOJE + "\"}"))).isEqualTo(200);
        MvcResult apagou = concluir(id, "{\"dataConclusao\":null}");
        assertThat(status(apagou)).isEqualTo(200);
        assertThat(corpo(apagou).get("dados").get("dataConclusao").isNull()).isTrue();
    }

    @Test
    void futuraEAnteriorAAprovacaoSaoRecusadas() throws Exception {
        long id = aprovado();
        for (String ruim : new String[] {HOJE.plusDays(1).toString(), HOJE.minusDays(1).toString(), "ontem", "31/12/2026"}) {
            MvcResult r = concluir(id, "{\"dataConclusao\":\"" + ruim + "\"}");
            assertThat(status(r)).as(ruim).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe uma data entre a aprovação e hoje.");
        }
        assertThat(jdbc.queryForObject("SELECT data_conclusao FROM orcamentos WHERE id = ?", Object.class, id)).isNull();
    }

    @Test
    void foraDeAprovadoRecebe422() throws Exception {
        long rascunho = rascunhoDe("Cliente A", "Box");
        long enviado = enviadoDe("Cliente B", "Box");
        for (long id : new long[] {rascunho, enviado}) {
            MvcResult r = concluir(id, "{\"dataConclusao\":\"" + HOJE + "\"}");
            assertThat(status(r)).isEqualTo(422);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A data de conclusão só vale para orçamento aprovado.");
        }
    }

    @Test
    void inexistenteRecebe404ESessaoRestritaRecebe403() throws Exception {
        MvcResult r = concluir(999999, "{\"dataConclusao\":null}");
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
        var restrito = mvc.perform(put("/api/orcamentos/1/conclusao").contentType("application/json")
                .content("{}").header("Authorization", "Bearer " + tokenRestrito())).andReturn();
        assertThat(restrito.getResponse().getStatus()).isEqualTo(403);
    }
}
