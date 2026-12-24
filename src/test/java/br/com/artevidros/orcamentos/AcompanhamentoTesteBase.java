package br.com.artevidros.orcamentos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.assinatura.AssinaturaTesteBase;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de acompanhamento (HU-15): lista, filtros e decisão. */
public abstract class AcompanhamentoTesteBase extends AssinaturaTesteBase {

    protected MvcResult listarBruto(String consulta) throws Exception {
        return chamar(get("/api/orcamentos" + (consulta.isEmpty() ? "" : "?" + consulta)));
    }

    protected JsonNode listar(String consulta) throws Exception {
        return corpo(listarBruto(consulta)).get("dados");
    }

    protected MvcResult aprovarBruto(long id) throws Exception {
        return chamar(post("/api/orcamentos/" + id + "/aprovar"));
    }

    protected MvcResult recusarBruto(long id) throws Exception {
        return chamar(post("/api/orcamentos/" + id + "/recusar"));
    }

    protected String statusDe(long id) {
        return jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id);
    }

    /** Orçamento de um cliente novo, já enviado. */
    protected long enviadoDe(String cliente, String descricao) throws Exception {
        long c = cadastrarCliente(cliente);
        jdbc.update("UPDATE clientes SET telefone = '31988221010', telefone_cif = NULL WHERE id = ?", c);
        long id = criar(corpoOrcamento(c, descricao, null, umItem())).get("id").asLong();
        enviar(id);
        return id;
    }

    /** Orçamento de um cliente novo, ainda rascunho. */
    protected long rascunhoDe(String cliente, String descricao) throws Exception {
        long c = cadastrarCliente(cliente);
        return criar(corpoOrcamento(c, descricao, null, umItem())).get("id").asLong();
    }
}
