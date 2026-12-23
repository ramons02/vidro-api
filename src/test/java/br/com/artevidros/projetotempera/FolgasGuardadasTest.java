package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-16 (T020): folgas guardadas por item e ação "Atualizar folgas da linha". FR-015 e SC-006. */
class FolgasGuardadasTest extends TemperaTesteBase {

    private void mudarFolgasDaSuprema(String largura, String altura) {
        jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_largura_cm = ?::numeric,"
                + " desconto_vidro_altura_cm = ?::numeric WHERE id = ?", largura, altura, suprema);
    }

    @Test
    void guardaNaPrimeiraAbertura() throws Exception {
        long id = aprovado(itemV1());
        long item = itensDe(id).get(0);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_tempera_itens", Integer.class)).isZero();
        projeto(id);
        assertThat(jdbc.queryForObject("SELECT desconto_vidro_largura_cm FROM projeto_tempera_itens"
                + " WHERE orcamento_item_id = ?", java.math.BigDecimal.class, item)).isEqualByComparingTo("6.0");
        assertThat(jdbc.queryForObject("SELECT folgas_guardadas_em IS NOT NULL FROM projeto_tempera_itens"
                + " WHERE orcamento_item_id = ?", Boolean.class, item)).isTrue();
    }

    @Test
    void linhaAlteradaDepoisNaoMudaOProjeto() throws Exception {
        long id = aprovado(itemV1());
        long item = itensDe(id).get(0);
        assertThat(peca(projeto(id), item).get("larguraCm").asString()).isEqualTo("47.0");
        mudarFolgasDaSuprema("7.0", "8.0");
        JsonNode folha = peca(projeto(id), item);
        assertThat(folha.get("larguraCm").asString()).isEqualTo("47.0");
        assertThat(folha.get("alturaCm").asString()).isEqualTo("109.0");
        assertThat(folha.get("descontoVidroLarguraCm").asString()).isEqualTo("6.0");
    }

    @Test
    void preenchimentoTardioQuandoALinhaGanhaFolgas() throws Exception {
        jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_largura_cm = NULL, desconto_vidro_altura_cm = NULL"
                + " WHERE id = ?", suprema);
        long id = aprovado(itemV1());
        long item = itensDe(id).get(0);
        assertThat(peca(projeto(id), item).get("erro").asString())
                .isEqualTo("Informe as folgas de vidro da linha Suprema 25.");
        mudarFolgasDaSuprema("6.0", "7.0");
        assertThat(peca(projeto(id), item).get("larguraCm").asString()).isEqualTo("47.0");
        mudarFolgasDaSuprema("9.0", "9.0");
        assertThat(peca(projeto(id), item).get("larguraCm").asString()).isEqualTo("47.0");
    }

    @Test
    void atualizarFolgasAntesDoEnvioAplicaAsNovas() throws Exception {
        long id = aprovadoPadrao();
        long item = itensDe(id).get(0);
        projeto(id);
        mudarFolgasDaSuprema("7.0", "8.0");
        MvcResult r = atualizarFolgasBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Folgas atualizadas.");
        JsonNode folha = peca(corpo(r).get("dados"), item);
        assertThat(folha.get("larguraCm").asString()).isEqualTo("46.0");
        assertThat(folha.get("alturaCm").asString()).isEqualTo("108.0");
        assertThat(peca(projeto(id), item).get("larguraCm").asString()).isEqualTo("46.0");
    }

    @Test
    void atualizarFolgasDepoisDoEnvioRecebe409() throws Exception {
        long id = aprovadoPadrao();
        long item = itensDe(id).get(0);
        projeto(id);
        assertThat(status(enviarTemperaBruto(id, "null", "PDF"))).isEqualTo(201);
        mudarFolgasDaSuprema("7.0", "8.0");
        MvcResult r = atualizarFolgasBruto(id);
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString())
                .isEqualTo("Há envio registrado; as folgas não podem mais ser atualizadas.");
        assertThat(peca(projeto(id), item).get("larguraCm").asString()).isEqualTo("47.0");
    }

    @Test
    void atualizarComLinhaSemFolgasRecebe422() throws Exception {
        long id = aprovado(itemV1());
        projeto(id);
        jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_largura_cm = NULL, desconto_vidro_altura_cm = NULL"
                + " WHERE id = ?", suprema);
        MvcResult r = atualizarFolgasBruto(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe as folgas de vidro da linha Suprema 25.");
        assertThat(peca(projeto(id), itensDe(id).get(0)).get("larguraCm").asString()).isEqualTo("47.0");
    }

    @Test
    void atualizarEmOrcamentoNaoAprovadoRecebe422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Vidros", null, itemAvulso())).get("id").asLong();
        assertThat(status(atualizarFolgasBruto(rascunho))).isEqualTo(422);
    }
}
