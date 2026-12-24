package br.com.artevidros.guiaobra;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.assinatura.ImagensTeste;
import br.com.artevidros.planocorte.PlanoCorteTesteBase;
import java.util.Base64;
import java.util.List;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes da guia do instalador e do cliente (HU-18): orçamento Aprovado e chamadas às rotas. */
public abstract class GuiaObraTesteBase extends PlanoCorteTesteBase {
    protected static final List<String> INSTALADOR_ESQUADRIA = List.of(
            "Separar as barras por perfil (marco, travessa, montante) conforme o plano de corte",
            "Cortar o marco em meia esquadria (45° e 45°)",
            "Cortar travessas e montantes das folhas em corte reto (90°)",
            "Montar o marco com cantoneiras e vedar os cantos",
            "Montar as folhas, rodízios, fecho e escovas de vedação",
            "Instalar o vidro com gaxeta e conferir esquadro e prumo",
            "Fixar no vão, vedar com silicone neutro e testar o deslizamento");
    protected static final List<String> INSTALADOR_VIDRO = List.of(
            "Separar os vidros e as ferragens conforme o projeto",
            "Conferir as medidas dos vãos na obra",
            "Instalar o vidro e as ferragens",
            "Fixar, vedar com silicone neutro e testar");
    protected static final List<String> CLIENTE = List.of(
            "Medidas e acabamento conferem com a proposta",
            "Abertura, fechamento e travas funcionando",
            "Vidros sem trincas ou riscos",
            "Local limpo e entulho retirado",
            "Orientações de uso e garantia recebidas");

    protected MvcResult guiaBruta(long id) throws Exception {
        return chamar(get("/api/guia-obra/" + id));
    }

    protected JsonNode guia(long id) throws Exception {
        return corpo(guiaBruta(id)).get("dados");
    }

    protected MvcResult marcarBruto(long orcamento, long etapa, boolean concluida) throws Exception {
        return chamarJson(put("/api/guia-obra/" + orcamento + "/etapas/" + etapa), "{\"concluida\":" + concluida + "}");
    }

    protected MvcResult entregarBruto(long id, byte[] png) throws Exception {
        return chamarJson(post("/api/guia-obra/" + id + "/entrega"),
                "{\"assinaturaPng\":\"" + Base64.getEncoder().encodeToString(png) + "\"}");
    }

    protected MvcResult entregarBruto(long id) throws Exception {
        return entregarBruto(id, ImagensTeste.traco());
    }

    protected MvcResult assinaturaBruta(long id) throws Exception {
        return chamar(get("/api/guia-obra/" + id + "/entrega/assinatura"));
    }

    /** Orçamento Aprovado com esquadria (janela de referência). */
    protected long comEsquadria() throws Exception {
        return aprovadoReferencia();
    }

    /** Orçamento Aprovado só com vidro. */
    protected long soVidro() throws Exception {
        return aprovado(umItem());
    }

    protected List<Long> etapasIds(long orcamento) {
        return jdbc.queryForList("SELECT id FROM guia_etapas WHERE orcamento_id = ? ORDER BY lista DESC, ordem", Long.class, orcamento);
    }

    protected void concluirTudo(long orcamento) throws Exception {
        for (long e : etapasIds(orcamento)) {
            marcarBruto(orcamento, e, true);
        }
    }

    protected JsonNode lista(JsonNode guia, String nome) {
        for (JsonNode l : guia.get("listas")) {
            if (l.get("lista").asString().equals(nome)) {
                return l;
            }
        }
        return null;
    }

    protected static List<String> descricoes(JsonNode lista) {
        List<String> r = new java.util.ArrayList<>();
        for (JsonNode e : lista.get("etapas")) {
            r.add(e.get("descricao").asString());
        }
        return r;
    }

    protected int totalEntregas(long orcamento) {
        return jdbc.queryForObject("SELECT count(*) FROM entregas_obra WHERE orcamento_id = ?", Integer.class, orcamento);
    }
}
