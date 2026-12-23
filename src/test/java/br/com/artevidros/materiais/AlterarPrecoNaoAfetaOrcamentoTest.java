package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** HU-06 (T013): alterar o preço grava só em materiais; o orçamento congelado mantém nome e preço. FR-006, SC-004. */
class AlterarPrecoNaoAfetaOrcamentoTest extends MaterialTesteBase {

    @BeforeEach
    void criarOrcamentoSimulado() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS orcamento_item_simulado (id INT PRIMARY KEY, nome_copiado TEXT, preco_copiado NUMERIC(12,2))");
        jdbc.update("DELETE FROM orcamento_item_simulado");
    }

    @AfterEach
    void removerOrcamentoSimulado() {
        jdbc.execute("DROP TABLE IF EXISTS orcamento_item_simulado");
    }

    @Test
    void orcamentoCongeladoMantemNomeEPreco() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        jdbc.update("INSERT INTO orcamento_item_simulado VALUES (1, 'Vidro A', 380.00)");
        assertThat(status(chamarJson(put("/api/materiais/" + id), corpo("Vidro A novo", "VIDRO", "M2", "450.00")))).isEqualTo(200);
        Map<String, Object> item = jdbc.queryForMap("SELECT nome_copiado, preco_copiado FROM orcamento_item_simulado");
        assertThat(item.get("nome_copiado")).isEqualTo("Vidro A");
        assertThat((BigDecimal) item.get("preco_copiado")).isEqualByComparingTo("380.00");
    }

    @Test
    void alterarOPrecoGravaSomenteEmMateriais() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        Map<String, Long> antes = contagensDasOutrasTabelas();
        List<Map<String, Object>> outras = jdbc.queryForList("SELECT * FROM usuarios");
        chamarJson(put("/api/materiais/" + id), corpo("Vidro A", "VIDRO", "M2", "450.00"));
        assertThat(contagensDasOutrasTabelas()).isEqualTo(antes);
        assertThat(jdbc.queryForList("SELECT * FROM usuarios")).isEqualTo(outras);
        assertThat(jdbc.queryForObject("SELECT preco FROM materiais WHERE id = ?", BigDecimal.class, id))
                .isEqualByComparingTo("450.00");
    }

    private Map<String, Long> contagensDasOutrasTabelas() {
        Map<String, Long> contagens = new java.util.TreeMap<>();
        for (String tabela : jdbc.queryForList("SELECT tablename FROM pg_tables WHERE schemaname = 'public'"
                + " AND tablename NOT IN ('materiais', 'flyway_schema_history') ORDER BY 1", String.class)) {
            contagens.put(tabela, jdbc.queryForObject("SELECT count(*) FROM \"" + tabela + "\"", Long.class));
        }
        return contagens;
    }
}
