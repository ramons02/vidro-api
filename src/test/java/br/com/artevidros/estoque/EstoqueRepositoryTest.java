package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-25 (T014): restrições do banco e consistência do saldo. FR-013, SC-004. */
class EstoqueRepositoryTest extends EstoqueTesteBase {

    @Test
    void bancoNaoAceitaQuantidadeNegativa() throws Exception {
        long id = item(ferragem("Roldana"), "0");
        assertThatThrownBy(() -> jdbc.update("UPDATE estoque_itens SET quantidade = -1 WHERE id = ?", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE estoque_itens SET quantidade_minima = -1 WHERE id = ?", id))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoNaoAceitaMovimentoInvalido() throws Exception {
        long id = item(ferragem("Roldana"), "0");
        long u = jdbc.queryForObject("SELECT id FROM usuarios LIMIT 1", Long.class);
        String sql = "INSERT INTO estoque_movimentos (estoque_item_id, tipo, quantidade, saldo_apos, data_movimento, usuario_id)"
                + " VALUES (?, ?, ?, ?, current_date, ?)";
        assertThatThrownBy(() -> jdbc.update(sql, id, "AJUSTE", 1, 1, u)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(sql, id, "ENTRADA", 0, 1, u)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(sql, id, "SAIDA", 1, -1, u)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void umItemPorMaterialNoBanco() throws Exception {
        long m = ferragem("Roldana");
        item(m, "0");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO estoque_itens (material_id) VALUES (?)", m))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void somaDeEntradasMenosSaidasIgualAQuantidade() throws Exception {
        long id = item(vidro("Incolor 8mm"), "0");
        entrada(id, "10.5");
        saida(id, "3.25");
        entrada(id, "0.125");
        saida(id, "100");
        saida(id, "1");
        java.math.BigDecimal soma = jdbc.queryForObject(
                "SELECT coalesce(sum(CASE tipo WHEN 'ENTRADA' THEN quantidade ELSE -quantidade END), 0)"
                        + " FROM estoque_movimentos WHERE estoque_item_id = ?", java.math.BigDecimal.class, id);
        assertThat(soma).isEqualByComparingTo(saldo(id));
        assertThat(saldo(id)).isEqualByComparingTo("6.375");
    }

    @Test
    void naoApagaMaterialComItemDeEstoque() throws Exception {
        long m = ferragem("Roldana");
        item(m, "0");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM materiais WHERE id = ?", m))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
