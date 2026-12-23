package br.com.artevidros.contratos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.propostas.PropostaTesteBase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de contratos e recibos (HU-27): orçamento Aprovado de R$ 4.600,00 e cliente fictício com contato. */
public abstract class DocumentosTesteBase extends PropostaTesteBase {
    protected long orcamentoId;

    @BeforeEach
    void prepararDocumentos() throws Exception {
        orcamentoId = aprovadoDe4600();
    }

    protected long aprovadoDe4600() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        chamar(post("/api/orcamentos/" + id + "/aprovar"));
        jdbc.update("UPDATE orcamentos SET valor_total = 4600.00 WHERE id = ?", id);
        return id;
    }

    protected long enviadoNaoAprovado() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        return id;
    }

    protected MvcResult gerarContratoBruto(long orcamento, String extras) throws Exception {
        return chamarJson(post("/api/contratos"), "{\"orcamentoId\":" + orcamento + extras + "}");
    }

    protected JsonNode gerarContrato(String extras) throws Exception {
        return corpo(gerarContratoBruto(orcamentoId, extras)).get("dados");
    }

    protected MvcResult modeloBruto() throws Exception {
        return chamar(get("/api/contratos/modelo"));
    }

    protected MvcResult salvarModeloBruto(String titulo, String texto, String entrada, String prazo, String garantia)
            throws Exception {
        java.util.Map<String, Object> corpo = new java.util.LinkedHashMap<>();
        corpo.put("titulo", titulo);
        corpo.put("texto", texto);
        corpo.put("entradaPercentual", new java.math.BigDecimal(entrada));
        corpo.put("prazoDiasUteis", Integer.valueOf(prazo));
        corpo.put("garantiaMeses", Integer.valueOf(garantia));
        return chamarJson(put("/api/contratos/modelo"), json.writeValueAsString(corpo));
    }

    protected MvcResult salvarModeloBruto(String texto) throws Exception {
        return salvarModeloBruto("Contrato revisado", texto, "40", "20", "24");
    }

    protected MvcResult reciboBruto(long orcamento, String valor, String referencia, String data) throws Exception {
        return chamarJson(post("/api/recibos"), "{\"orcamentoId\":" + orcamento + ",\"valor\":" + valor
                + ",\"referencia\":\"" + referencia + "\",\"dataRecebimento\":\"" + data + "\"}");
    }

    protected JsonNode recibo(String valor) throws Exception {
        return corpo(reciboBruto(orcamentoId, valor, "Entrada", java.time.LocalDate.now().toString())).get("dados");
    }

    protected MvcResult resumoRecibosBruto(long orcamento) throws Exception {
        return chamar(get("/api/recibos/orcamento/" + orcamento));
    }

    protected JsonNode resumoRecibos() throws Exception {
        return corpo(resumoRecibosBruto(orcamentoId)).get("dados");
    }

    protected MvcResult alternarReciboBruto(long id) throws Exception {
        return chamar(patch("/api/recibos/" + id + "/toggle-status"));
    }

    protected MvcResult pdfContratoBruto(long id) throws Exception {
        return chamar(get("/api/contratos/" + id + "/pdf"));
    }

    protected MvcResult pdfReciboBruto(long id) throws Exception {
        return chamar(get("/api/recibos/" + id + "/pdf"));
    }
}
