package br.com.artevidros.financeiro;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.assertj.core.api.Assertions.assertThat;
import br.com.artevidros.planocorte.PlanoCorteTesteBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes do financeiro (HU-19): obras com valor conhecido, lançamentos por SQL ou pela API. */
public abstract class FinanceiroTesteBase extends PlanoCorteTesteBase {

    protected static LocalDate hoje() {
        return LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    }

    /** Obra (orçamento Aprovado) do cliente padrão com o valor total informado. */
    protected long obra(String valor) throws Exception {
        long id = aprovadoReferencia();
        jdbc.update("UPDATE orcamentos SET valor_total = ?::numeric WHERE id = ?", valor, id);
        return id;
    }

    /** Obra de um cliente novo, com descrição e valor total. */
    protected long obraDe(String cliente, String descricao, String valor) throws Exception {
        long c = cadastrarCliente(cliente);
        jdbc.update("UPDATE clientes SET telefone = '31988221010', telefone_cif = NULL WHERE id = ?", c);
        long id = criar(corpoOrcamento(c, descricao, null, umItem())).get("id").asLong();
        enviar(id);
        chamar(post("/api/orcamentos/" + id + "/aprovar"));
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("APROVADO");
        jdbc.update("UPDATE orcamentos SET valor_total = ?::numeric WHERE id = ?", valor, id);
        return id;
    }

    protected long usuarioId() {
        return jdbc.queryForObject("SELECT id FROM usuarios ORDER BY id LIMIT 1", Long.class);
    }

    /** Lançamento realizado por SQL (preparação rápida de cenários). */
    protected void realizado(long obra, String tipo, String data, String valor) {
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento, valor, usuario_id)"
                + " VALUES (?, ?, 'REALIZADO', ?::date, ?::numeric, ?)", obra, tipo, data, valor, usuarioId());
    }

    /** Receita prevista por SQL. */
    protected void prevista(long obra, String vencimento, String valor) {
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, vencimento, valor, usuario_id)"
                + " VALUES (?, 'RECEITA', 'PREVISTO', ?::date, ?::numeric, ?)", obra, vencimento, valor, usuarioId());
    }

    protected static String corpoLancamento(Long obra, String tipo, String situacao, String data, String vencimento,
            String valor, String descricao) {
        return "{" + (obra == null ? "" : "\"orcamentoId\":" + obra + ",") + "\"tipo\":\"" + tipo + "\",\"situacao\":\""
                + situacao + "\"," + (data == null ? "" : "\"dataLancamento\":\"" + data + "\",")
                + (vencimento == null ? "" : "\"vencimento\":\"" + vencimento + "\",") + "\"valor\":"
                + (valor == null ? "null" : "\"" + valor + "\"") + (descricao == null ? "" : ",\"descricao\":\"" + descricao + "\"")
                + "}";
    }

    protected MvcResult lancarBruto(Long obra, String tipo, String situacao, String data, String vencimento, String valor) throws Exception {
        return chamarJson(post("/api/lancamentos"), corpoLancamento(obra, tipo, situacao, data, vencimento, valor, null));
    }

    protected JsonNode lancar(long obra, String tipo, String data, String valor) throws Exception {
        return corpo(lancarBruto(obra, tipo, "REALIZADO", data, null, valor)).get("dados");
    }

    protected MvcResult editarBruto(long id, String corpo) throws Exception {
        return chamarJson(put("/api/lancamentos/" + id), corpo);
    }

    protected MvcResult excluirBruto(long id) throws Exception {
        return chamar(delete("/api/lancamentos/" + id));
    }

    protected MvcResult parcelasBruto(Long obra, Integer percentual, String vencEntrada, String vencSaldo) throws Exception {
        return chamarJson(post("/api/lancamentos/parcelas-padrao"), "{" + (obra == null ? "" : "\"orcamentoId\":" + obra + ",")
                + (percentual == null ? "" : "\"percentualEntrada\":" + percentual + ",") + "\"vencimentoEntrada\":\""
                + vencEntrada + "\",\"vencimentoSaldo\":\"" + vencSaldo + "\"}");
    }

    protected MvcResult resumoBruto(String de, String ate) throws Exception {
        return chamar(de == null ? get("/api/financeiro/resumo") : get("/api/financeiro/resumo?de=" + de + "&ate=" + ate));
    }

    protected JsonNode resumo(String de, String ate) throws Exception {
        return corpo(resumoBruto(de, ate)).get("dados");
    }

    protected JsonNode porObra(JsonNode lista, long orcamentoId) {
        for (JsonNode l : lista) {
            if (l.get("orcamentoId").asLong() == orcamentoId) {
                return l;
            }
        }
        return null;
    }

    protected int totalLancamentos(long obra) {
        return jdbc.queryForObject("SELECT count(*) FROM lancamentos_financeiros WHERE orcamento_id = ? AND ativo", Integer.class, obra);
    }
}
