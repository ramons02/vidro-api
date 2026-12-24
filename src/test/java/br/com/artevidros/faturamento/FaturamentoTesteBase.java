package br.com.artevidros.faturamento;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.inicio.InicioTesteBase;
import org.junit.jupiter.api.BeforeEach;
import tools.jackson.databind.JsonNode;

/** Base dos testes da HU-31: relógio fixo em 23/12/2026 e limites na carga inicial. */
public abstract class FaturamentoTesteBase extends InicioTesteBase {

    @BeforeEach
    void limitesIniciais() {
        jdbc.update("DELETE FROM vendas_externas");
        jdbc.update("DELETE FROM limites_mei");
        jdbc.update("INSERT INTO limites_mei (ano, valor) VALUES (2026, 81000.00), (2027, 110000.00), (2028, 140000.00)");
    }

    protected JsonNode faturamento(String query) throws Exception {
        return corpo(chamar(get("/api/faturamento" + query))).get("dados");
    }

    /** Orçamento aprovado com data de conclusão (ou sem, se nula). */
    protected long obra(String valor, String conclusao) {
        long id = aprovadoEm(valor, "2026-03-10T12:00:00-03:00");
        if (conclusao != null) {
            jdbc.update("UPDATE orcamentos SET data_conclusao = ?::date WHERE id = ?", conclusao, id);
        }
        return id;
    }

    protected void externa(String data, String valor) {
        jdbc.update("INSERT INTO vendas_externas (data_venda, valor, descricao, usuario_id) VALUES (?::date, ?::numeric, 'Venda por fora', ?)",
                data, valor, usuarioId());
    }
}
