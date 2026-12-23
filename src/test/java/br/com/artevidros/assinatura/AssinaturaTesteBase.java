package br.com.artevidros.assinatura;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.propostas.PropostaTesteBase;
import java.util.Base64;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de assinatura: orçamento enviado e chamadas à rota. */
public abstract class AssinaturaTesteBase extends PropostaTesteBase {
    protected static final String IP = "203.0.113.7";
    protected static final String APARELHO = "AparelhoFicticio/1.0";

    protected static String corpoAssinatura(byte[] png) {
        return "{\"imagemPng\":\"" + Base64.getEncoder().encodeToString(png) + "\"}";
    }

    protected MvcResult assinarBruto(long id, byte[] png) throws Exception {
        return mvc.perform(post("/api/orcamentos/" + id + "/assinatura").header("Authorization", "Bearer " + token)
                .header("X-Forwarded-For", IP).header("User-Agent", APARELHO)
                .contentType("application/json").content(corpoAssinatura(png))).andReturn();
    }

    protected MvcResult assinarBruto(long id) throws Exception {
        return assinarBruto(id, ImagensTeste.traco());
    }

    protected JsonNode assinar(long id) throws Exception {
        return corpo(assinarBruto(id)).get("dados");
    }

    protected MvcResult consultarBruto(long id) throws Exception {
        return chamar(get("/api/orcamentos/" + id + "/assinatura"));
    }

    protected long orcamentoEnviado() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        return id;
    }

    protected int totalAssinaturas(long id) {
        return jdbc.queryForObject("SELECT count(*) FROM assinaturas_proposta WHERE orcamento_id = ?", Integer.class, id);
    }
}
