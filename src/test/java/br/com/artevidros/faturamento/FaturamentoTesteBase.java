package br.com.artevidros.faturamento;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.inicio.InicioTesteBase;
import org.junit.jupiter.api.BeforeEach;
import tools.jackson.databind.JsonNode;

/** Base dos testes da HU-31: relógio fixo em 23/12/2026, limites na carga inicial e sem abertura configurada. */
public abstract class FaturamentoTesteBase extends InicioTesteBase {

    @BeforeEach
    void limitesIniciais() {
        jdbc.update("DELETE FROM vendas_externas");
        jdbc.update("DELETE FROM configuracao_mei");
        jdbc.update("DELETE FROM limites_mei");
        jdbc.update("INSERT INTO limites_mei (ano, valor) VALUES (2026, 81000.00), (2027, 110000.00), (2028, 140000.00)");
    }

    protected JsonNode faturamento(String query) throws Exception {
        return corpo(chamar(get("/api/faturamento" + query))).get("dados");
    }

    /** Lançamento financeiro direto no banco, sobre um orçamento aprovado novo. */
    protected void lancamento(String tipo, String situacao, String valor, String data, String vencimento) {
        long orc = aprovadoEm("50000.00", "2026-03-10T12:00:00-03:00");
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento, vencimento, valor, usuario_id)"
                + " VALUES (?, ?, ?, ?::date, ?::date, ?::numeric, ?)", orc, tipo, situacao, data, vencimento, valor, usuarioId());
    }

    /** Receita recebida (REALIZADO) na data informada. */
    protected void recebido(String valor, String data) {
        lancamento("RECEITA", "REALIZADO", valor, data, null);
    }

    protected void externa(String data, String valor) {
        jdbc.update("INSERT INTO vendas_externas (data_venda, valor, descricao_cif, usuario_id) VALUES (?::date, ?::numeric, ?, ?)",
                data, valor, cif("Venda por fora"), usuarioId());
    }
}
