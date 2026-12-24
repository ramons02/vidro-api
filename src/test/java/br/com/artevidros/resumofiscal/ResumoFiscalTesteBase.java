package br.com.artevidros.resumofiscal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.orcamentos.AcompanhamentoTesteBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;

/** Base da HU-29: cliente com CPF ou CNPJ fictícios, vidraçaria cadastrada e chamadas às rotas fiscais. */
public abstract class ResumoFiscalTesteBase extends AcompanhamentoTesteBase {
    protected static final String CPF = "52998224725";
    protected static final String CNPJ = "12ABC34501DE35";
    protected static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final String VIDRACARIA = "{\"nome\":\"Vidraçaria Exemplo\",\"cnpj\":\"11.222.333/0001-81\","
            + "\"logradouro\":\"Rua das Flores\",\"numero\":\"100\",\"bairro\":\"Centro\",\"cidade\":\"Belo Horizonte\","
            + "\"uf\":\"MG\",\"cep\":\"30123-456\",\"telefone\":\"(31) 3333-4444\",\"email\":\"contato@exemplo.com.br\"}";

    @BeforeEach
    void vidracariaCadastrada() throws Exception {
        jdbc.update("DELETE FROM dados_vidracaria");
        chamarJson(put("/api/vidracaria"), VIDRACARIA);
    }

    /** Dados fiscais completos do cliente; {@code documento} nulo deixa o documento como está. */
    protected void completarCliente(long id, String documento) throws Exception {
        String doc = documento == null ? "" : ",\"documento\":\"" + documento + "\"";
        MvcResult r = chamarJson(put("/api/clientes/" + id), "{\"nome\":\"Maria Fernandes\",\"telefone\":\"31988221010\","
                + "\"endereco\":\"Rua Secreta\",\"cidade\":\"Belo Horizonte\",\"numero\":\"123-A\",\"bairro\":\"Bairro Secreto\","
                + "\"uf\":\"MG\",\"cep\":\"30123456\"" + doc + "}");
        if (status(r) != 200) {
            throw new IllegalStateException("cliente: " + r.getResponse().getContentAsString());
        }
    }

    protected MvcResult nota(long id, String corpo) throws Exception {
        return chamarJson(put("/api/orcamentos/" + id + "/nota"), corpo);
    }

    protected MvcResult resumo(long id) throws Exception {
        return chamar(get("/api/orcamentos/" + id + "/resumo-fiscal"));
    }

    protected MvcResult concluir(long id, LocalDate data) throws Exception {
        return chamarJson(put("/api/orcamentos/" + id + "/conclusao"), "{\"dataConclusao\":\"" + data + "\"}");
    }

    protected boolean solicitarNf(long id) {
        return jdbc.queryForObject("SELECT solicitar_nf FROM orcamentos WHERE id = ?", Boolean.class, id);
    }

    /** Orçamento aprovado do cliente {@code clienteId} da base. */
    protected long aprovadoDoCliente() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Box", null, umItem())).get("id").asLong();
        enviar(id);
        assertOk(aprovarBruto(id));
        return id;
    }

    private void assertOk(MvcResult r) throws Exception {
        if (status(r) != 200) {
            throw new IllegalStateException(r.getResponse().getContentAsString());
        }
    }
}
