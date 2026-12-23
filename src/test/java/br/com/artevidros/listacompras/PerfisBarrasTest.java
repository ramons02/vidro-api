package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-26 (T006): perfis com a quantidade igual ao número de barras do plano de corte. FR-002 e CA-2. */
class PerfisBarrasTest extends ListaComprasTesteBase {

    @Test
    void quantidadeDosPerfisEIgualAsBarrasDoPlanoDeCorte() throws Exception {
        long id = aprovado(itemV1());
        JsonNode plano = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/plano-corte/" + id))).get("dados");
        assertThat(plano.get("totalBarras").asInt()).isEqualTo(5);

        JsonNode lista = lista(id);
        int soma = 0;
        for (JsonNode g : plano.get("grupos")) {
            String perfil = g.get("perfil").asString();
            JsonNode l = linha(lista, perfil);
            assertThat(l).as(perfil).isNotNull();
            assertThat(l.get("unidade").asString()).isEqualTo("barra");
            assertThat(l.get("cadastrado").asBoolean()).isTrue();
            assertThat(l.get("necessario").decimalValue()).isEqualByComparingTo(BigDecimal.valueOf(g.get("barras").size()));
            soma += l.get("necessario").asInt();
        }
        assertThat(soma).isEqualTo(5);
    }

    @Test
    void mesmoPerfilEmDoisItensDoOrcamentoNaoEhSomadoDuasVezes() throws Exception {
        long id = aprovado(itemV1(), itemV1());
        JsonNode plano = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/plano-corte/" + id))).get("dados");
        JsonNode lista = lista(id);
        int soma = 0;
        for (JsonNode g : plano.get("grupos")) {
            soma += linha(lista, g.get("perfil").asString()).get("necessario").asInt();
        }
        assertThat(soma).isEqualTo(plano.get("totalBarras").asInt());
    }

    @Test
    void orcamentoSoComVidroNaoTemPerfis() throws Exception {
        long id = aprovado(itemAvulso());
        JsonNode lista = lista(id);
        assertThat(linha(lista, "Marco Suprema 25")).isNull();
        assertThat(linha(lista, "Temperado incolor 8mm")).isNotNull();
    }

    @Test
    void perfilSemMaterialNoCadastroApareceComoNaoCadastrado() throws Exception {
        jdbc.update("DELETE FROM materiais WHERE id = ?", montante);
        long id = aprovado(itemV1());
        JsonNode lista = lista(id);
        JsonNode l = linha(lista, "Montante Suprema 25");
        assertThat(l).isNotNull();
        assertThat(l.get("cadastrado").asBoolean()).isFalse();
        assertThat(l.get("precoUnitario").decimalValue()).isEqualByComparingTo("0");
        assertThat(grupo(lista, "Sem fornecedor").get("itens")).hasSize(1);
    }
}
