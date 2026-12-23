package br.com.artevidros.estoque;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de estoque (HU-25). O banco é limpo pela base de integração. Dados fictícios. */
abstract class EstoqueTesteBase extends AdminIntegracaoBase {

    @BeforeEach
    void limparMateriais() {
        jdbc.update("DELETE FROM materiais");
    }

    protected static LocalDate hoje() {
        return LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    }

    protected JsonNode dados(MvcResult r) throws Exception {
        return corpo(r).get("dados");
    }

    protected String mensagem(MvcResult r) throws Exception {
        return corpo(r).get("mensagem").asString();
    }

    protected long material(String nome, String categoria, String unidade) throws Exception {
        String c = "{\"nome\":\"" + nome + "\",\"categoria\":\"" + categoria + "\",\"unidade\":\"" + unidade
                + "\",\"preco\":\"10.00\"}";
        return dados(chamarJson(post("/api/materiais"), c)).get("id").asLong();
    }

    protected long vidro(String nome) throws Exception {
        return material(nome, "VIDRO", "M2");
    }

    protected long ferragem(String nome) throws Exception {
        return material(nome, "FERRAGEM", "UN");
    }

    protected long perfil(String nome) throws Exception {
        return material(nome, "PERFIL", "BARRA");
    }

    protected MvcResult adicionarBruto(long materialId, String minimo) throws Exception {
        return chamarJson(post("/api/estoque"), "{\"materialId\":" + materialId + ",\"quantidadeMinima\":" + minimo + "}");
    }

    /** Adiciona o material ao estoque e devolve o id do item. */
    protected long item(long materialId, String minimo) throws Exception {
        MvcResult r = adicionarBruto(materialId, minimo);
        if (status(r) != 201) {
            throw new IllegalStateException("adicionar falhou: " + status(r));
        }
        return dados(r).get("id").asLong();
    }

    protected MvcResult movimentar(long itemId, String tipo, String quantidade, String data, String obs) throws Exception {
        String corpo = "{\"tipo\":\"" + tipo + "\",\"quantidade\":" + quantidade
                + (data == null ? "" : ",\"dataMovimento\":\"" + data + "\"")
                + (obs == null ? "" : ",\"observacao\":\"" + obs + "\"") + "}";
        return chamarJson(post("/api/estoque/" + itemId + "/movimentos"), corpo);
    }

    protected MvcResult entrada(long itemId, String quantidade) throws Exception {
        return movimentar(itemId, "ENTRADA", quantidade, null, null);
    }

    protected MvcResult saida(long itemId, String quantidade) throws Exception {
        return movimentar(itemId, "SAIDA", quantidade, null, null);
    }

    protected java.math.BigDecimal saldo(long itemId) {
        return jdbc.queryForObject("SELECT quantidade FROM estoque_itens WHERE id = ?", java.math.BigDecimal.class, itemId);
    }
}
