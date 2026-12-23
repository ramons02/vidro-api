package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-16 (T016): lapidação e furos por item. FR-006 e CA-2. */
class ItemLapidacaoTest extends TemperaTesteBase {

    private long orcamento;
    private long avulso;

    private void preparar() throws Exception {
        orcamento = aprovadoPadrao();
        avulso = itensDe(orcamento).get(1);
    }

    @Test
    void salvaEMantemAoRecarregar() throws Exception {
        preparar();
        MvcResult r = salvarItemBruto(orcamento, avulso,
                "{\"lapidacao\":\"POLIDA\",\"furosQuantidade\":2,\"furoDiametroMm\":\"12.0\","
                        + "\"observacao\":\"Furos a 10 cm da borda\"}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Dados do vidro salvos.");
        JsonNode devolvida = corpo(r).get("dados");
        assertThat(devolvida.get("itemId").asLong()).isEqualTo(avulso);
        assertThat(devolvida.get("lapidacao").asString()).isEqualTo("POLIDA");
        JsonNode p = peca(projeto(orcamento), avulso);
        assertThat(p.get("lapidacao").asString()).isEqualTo("POLIDA");
        assertThat(p.get("furosQuantidade").asInt()).isEqualTo(2);
        assertThat(p.get("furoDiametroMm").asString()).isEqualTo("12.0");
        assertThat(p.get("observacao").asString()).isEqualTo("Furos a 10 cm da borda");
    }

    @Test
    void itemNovoComecaRetaESemFuros() throws Exception {
        preparar();
        JsonNode p = peca(projeto(orcamento), avulso);
        assertThat(p.get("lapidacao").asString()).isEqualTo("RETA");
        assertThat(p.get("furosQuantidade").asInt()).isZero();
        assertThat(p.get("furoDiametroMm").isNull()).isTrue();
    }

    @Test
    void semFurosLimpaODiametro() throws Exception {
        preparar();
        salvarItemBruto(orcamento, avulso, "{\"lapidacao\":\"BISOTE\",\"furosQuantidade\":1,\"furoDiametroMm\":\"8.0\"}");
        salvarItemBruto(orcamento, avulso, "{\"lapidacao\":\"BISOTE\",\"furosQuantidade\":0,\"furoDiametroMm\":\"8.0\"}");
        JsonNode p = peca(projeto(orcamento), avulso);
        assertThat(p.get("furosQuantidade").asInt()).isZero();
        assertThat(p.get("furoDiametroMm").isNull()).isTrue();
        assertThat(p.get("lapidacao").asString()).isEqualTo("BISOTE");
    }

    @Test
    void lapidacaoInvalidaRecebe400() throws Exception {
        preparar();
        MvcResult r = salvarItemBruto(orcamento, avulso, "{\"lapidacao\":\"OUTRA\",\"furosQuantidade\":0}");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Lapidação inválida.");
        assertThat(status(salvarItemBruto(orcamento, avulso, "{\"furosQuantidade\":0}"))).isEqualTo(400);
    }

    @Test
    void furosSemDiametroRecebe400() throws Exception {
        preparar();
        MvcResult r = salvarItemBruto(orcamento, avulso, "{\"lapidacao\":\"RETA\",\"furosQuantidade\":2}");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe o diâmetro dos furos.");
        assertThat(status(salvarItemBruto(orcamento, avulso,
                "{\"lapidacao\":\"RETA\",\"furosQuantidade\":2,\"furoDiametroMm\":\"0\"}"))).isEqualTo(400);
    }

    @Test
    void quantidadeDeFurosForaDeZeroACinquentaRecebe400() throws Exception {
        preparar();
        for (String q : new String[] {"-1", "51"}) {
            MvcResult r = salvarItemBruto(orcamento, avulso,
                    "{\"lapidacao\":\"RETA\",\"furosQuantidade\":" + q + ",\"furoDiametroMm\":\"10.0\"}");
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Quantidade de furos inválida.");
        }
        assertThat(status(salvarItemBruto(orcamento, avulso,
                "{\"lapidacao\":\"RETA\",\"furosQuantidade\":50,\"furoDiametroMm\":\"10.0\"}"))).isEqualTo(200);
    }

    @Test
    void observacaoLongaRecebe400() throws Exception {
        preparar();
        String longa = "a".repeat(201);
        assertThat(status(salvarItemBruto(orcamento, avulso,
                "{\"lapidacao\":\"RETA\",\"furosQuantidade\":0,\"observacao\":\"" + longa + "\"}"))).isEqualTo(400);
    }

    @Test
    void itemQueNaoFazParteRecebe422() throws Exception {
        preparar();
        long comum = itensDe(orcamento).get(2);
        MvcResult r = salvarItemBruto(orcamento, comum, "{\"lapidacao\":\"RETA\",\"furosQuantidade\":0}");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Este item não faz parte do projeto para têmpera.");
        long outro = aprovado(itemAvulso());
        assertThat(status(salvarItemBruto(orcamento, itensDe(outro).get(0), "{\"lapidacao\":\"RETA\",\"furosQuantidade\":0}")))
                .isEqualTo(422);
        assertThat(status(salvarItemBruto(orcamento, 987654L, "{\"lapidacao\":\"RETA\",\"furosQuantidade\":0}")))
                .isEqualTo(422);
    }

    @Test
    void orcamentoNaoAprovadoRecebe422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Vidros", null, itemAvulso())).get("id").asLong();
        MvcResult r = salvarItemBruto(rascunho, itensDe(rascunho).get(0), "{\"lapidacao\":\"RETA\",\"furosQuantidade\":0}");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString())
                .isEqualTo("O projeto para têmpera só é gerado para orçamento Aprovado.");
    }
}
