package br.com.artevidros.orcamentos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de orçamento: banco limpo, sequência reiniciada, um cliente e um vidro de R$ 380,00 por m². */
public abstract class OrcamentoTesteBase extends AdminIntegracaoBase {
    protected long clienteId;
    protected long vidroId;

    @BeforeEach
    void prepararOrcamentos() throws Exception {
        jdbc.update("DELETE FROM clientes");
        jdbc.update("DELETE FROM materiais");
        jdbc.execute("ALTER SEQUENCE orcamento_numero_seq RESTART WITH 1");
        clienteId = cadastrarCliente("Maria Teste");
        vidroId = cadastrarMaterial("Temperado incolor 8mm", "VIDRO", "M2", "380.00");
    }

    protected long cadastrarCliente(String nome) throws Exception {
        return corpo(chamarJson(post("/api/clientes"), "{\"nome\":\"" + nome + "\"}")).get("dados").get("id").asLong();
    }

    protected long cadastrarMaterial(String nome, String categoria, String unidade, String preco) throws Exception {
        String c = "{\"nome\":\"" + nome + "\",\"categoria\":\"" + categoria + "\",\"unidade\":\"" + unidade
                + "\",\"preco\":\"" + preco + "\"}";
        return corpo(chamarJson(post("/api/materiais"), c)).get("dados").get("id").asLong();
    }

    protected static String item(long materialId, String largura, String altura, int quantidade) {
        return "{\"tipo\":\"VIDRO\",\"materialId\":" + materialId + ",\"larguraCm\":\"" + largura + "\",\"alturaCm\":\""
                + altura + "\",\"quantidade\":" + quantidade + "}";
    }

    protected String umItem() {
        return item(vidroId, "120.0", "190.0", 1);
    }

    /** Corpo de criação com identificador local novo; {@code extras} entra antes dos itens (por exemplo percentual). */
    protected String corpoOrcamento(Long cliente, String descricao, String extras, String... itens) {
        return "{\"idLocal\":\"" + UUID.randomUUID() + "\"," + (cliente == null ? "" : "\"clienteId\":" + cliente + ",")
                + (descricao == null ? "" : "\"descricao\":\"" + descricao + "\",") + (extras == null ? "" : extras + ",")
                + "\"itens\":[" + String.join(",", itens) + "]}";
    }

    protected String corpoPadrao() {
        return corpoOrcamento(clienteId, "Box de banheiro", null, umItem());
    }

    protected MvcResult criarBruto(String corpo) throws Exception {
        return chamarJson(post("/api/orcamentos"), corpo);
    }

    protected JsonNode criar(String corpo) throws Exception {
        return corpo(criarBruto(corpo)).get("dados");
    }

    protected JsonNode criarPadrao() throws Exception {
        return criar(corpoPadrao());
    }

    /** Corpo de PUT: o corpo de criação sem o idLocal, mais a versão. */
    protected static String comVersao(String corpoCriacao, int versao) {
        return corpoCriacao.replaceFirst("\\{", "{\"versao\":" + versao + ",");
    }
}
