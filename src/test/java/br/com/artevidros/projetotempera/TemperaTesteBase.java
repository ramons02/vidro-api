package br.com.artevidros.projetotempera;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.propostas.PropostaTesteBase;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Base dos testes do projeto para têmpera (HU-16): linha Suprema 25 com folgas de vidro 6 e 7, vidro "Temperado
 * incolor 8mm" marcado como temperado e orçamento Aprovado com esquadria 200 x 120 de 4 folhas, vidro avulso 100 x 80
 * (2 peças) e um vidro comum.
 */
public abstract class TemperaTesteBase extends PropostaTesteBase {
    protected long comumId;

    @BeforeEach
    void prepararTempera() throws Exception {
        jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_largura_cm = 6.0, desconto_vidro_altura_cm = 7.0"
                + " WHERE id = ?", suprema);
        jdbc.update("UPDATE materiais SET temperado = true, espessura_mm = 8 WHERE id = ?", vidroId);
        comumId = cadastrarMaterial("Comum incolor 4mm", "VIDRO", "M2", "120.00");
    }

    @AfterEach
    void desfazerEnvios() {
        jdbc.update("DELETE FROM envios_tempera");
    }

    /** Mantido por compatibilidade: a tabela e a coluna de fornecedores agora vêm da migração da HU-21. */
    protected void garantirFornecedores() {
        // nada a criar
    }

    /** Fornecedor de teste; o WhatsApp pode vir formatado e é gravado só com dígitos. Sempre tem um telefone. */
    protected long fornecedor(String nome, String whatsapp) {
        String digitos = whatsapp == null ? null : whatsapp.replaceAll("\\D", "");
        return jdbc.queryForObject(
                "INSERT INTO fornecedores (nome, telefone_cif, whatsapp_cif, prazo_medio_dias) VALUES (?, ?, ?, 5)"
                        + " RETURNING id", Long.class, nome, cif("3133334444"), digitos == null ? null : cif(digitos));
    }

    protected void vincular(long materialId, Long fornecedorId) {
        jdbc.update("UPDATE materiais SET fornecedor_id = ? WHERE id = ?", fornecedorId, materialId);
    }

    protected String itemAvulso() {
        return item(vidroId, "100.0", "80.0", 2);
    }

    protected String itemComum() {
        return item(comumId, "50.0", "50.0", 1);
    }

    /** Cria o orçamento, envia e aprova. */
    protected long aprovado(String... itens) throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Janela e vidros", null, itens)).get("id").asLong();
        enviar(id);
        aprovarBruto(id);
        return id;
    }

    /** O orçamento da carga de teste: esquadria, vidro avulso temperado e vidro comum. */
    protected long aprovadoPadrao() throws Exception {
        return aprovado(itemV1(), itemAvulso(), itemComum());
    }

    protected MvcResult aprovarBruto(long id) throws Exception {
        return chamar(post("/api/orcamentos/" + id + "/aprovar"));
    }

    protected List<Long> itensDe(long orcamentoId) {
        return jdbc.queryForList("SELECT id FROM orcamento_itens WHERE orcamento_id = ? ORDER BY posicao", Long.class,
                orcamentoId);
    }

    protected MvcResult projetoBruto(long id) throws Exception {
        return chamar(get("/api/projeto-tempera/" + id));
    }

    protected JsonNode projeto(long id) throws Exception {
        return corpo(projetoBruto(id)).get("dados");
    }

    protected MvcResult salvarItemBruto(long orcamento, long item, String corpo) throws Exception {
        return chamarJson(put("/api/projeto-tempera/" + orcamento + "/itens/" + item), corpo);
    }

    protected MvcResult atualizarFolgasBruto(long id) throws Exception {
        return chamar(post("/api/projeto-tempera/" + id + "/atualizar-folgas"));
    }

    protected MvcResult pdfTemperaBruto(long id, String fornecedorId) throws Exception {
        return chamarJson(post("/api/projeto-tempera/" + id + "/pdf"), "{\"fornecedorId\":" + fornecedorId + "}");
    }

    protected MvcResult enviarTemperaBruto(long id, String fornecedorId, String canal) throws Exception {
        return chamarJson(post("/api/projeto-tempera/" + id + "/envios"),
                "{\"fornecedorId\":" + fornecedorId + ",\"canal\":\"" + canal + "\"}");
    }

    /** Peça do item no projeto (procura em todos os grupos). */
    protected static JsonNode peca(JsonNode projeto, long itemId) {
        for (JsonNode g : projeto.get("grupos")) {
            for (JsonNode p : g.get("pecas")) {
                if (p.get("itemId").asLong() == itemId) {
                    return p;
                }
            }
        }
        return null;
    }
}
