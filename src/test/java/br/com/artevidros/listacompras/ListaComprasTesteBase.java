package br.com.artevidros.listacompras;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.projetotempera.TemperaTesteBase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Base dos testes de integração da lista de compras (HU-26): perfis cadastrados como materiais, fornecedores
 * fictícios e o orçamento Aprovado da carga da HU-16 (esquadria 200 x 120, vidro avulso e vidro comum).
 */
public abstract class ListaComprasTesteBase extends TemperaTesteBase {
    protected long marco;
    protected long travessa;
    protected long montante;
    protected long fornecedorAluminio;
    protected long fornecedorVidro;

    @BeforeEach
    void prepararCompras() throws Exception {
        marco = cadastrarMaterial("Marco Suprema 25", "PERFIL", "BARRA", "180.00");
        travessa = cadastrarMaterial("Travessa Suprema 25", "PERFIL", "BARRA", "150.00");
        montante = cadastrarMaterial("Montante Suprema 25", "PERFIL", "BARRA", "120.00");
        fornecedorAluminio = fornecedor("Alumínios Exemplo", null);
        fornecedorVidro = fornecedor("Vidraçaria Exemplo", "31 98822-1010");
        vincular(marco, fornecedorAluminio);
        vincular(travessa, fornecedorAluminio);
        vincular(montante, fornecedorAluminio);
        vincular(vidroId, fornecedorVidro);
    }

    protected MvcResult listaBruta(long id, String consulta) throws Exception {
        return chamar(get("/api/lista-compras/orcamento/" + id + consulta));
    }

    protected JsonNode lista(long id) throws Exception {
        return corpo(listaBruta(id, "")).get("dados");
    }

    protected MvcResult excelBruto(long id, String consulta) throws Exception {
        return chamar(get("/api/lista-compras/orcamento/" + id + "/excel" + consulta));
    }

    protected void estoque(long materialId, String quantidade) {
        jdbc.update("INSERT INTO estoque_itens (material_id, quantidade) VALUES (?, ?::numeric)", materialId, quantidade);
    }

    protected static JsonNode grupo(JsonNode lista, String fornecedor) {
        for (JsonNode g : lista.get("grupos")) {
            if (g.get("fornecedorNome").asString().equals(fornecedor)) {
                return g;
            }
        }
        return null;
    }

    protected static JsonNode linha(JsonNode lista, String material) {
        for (JsonNode g : lista.get("grupos")) {
            for (JsonNode i : g.get("itens")) {
                if (i.get("nome").asString().equals(material)) {
                    return i;
                }
            }
        }
        return null;
    }
}
