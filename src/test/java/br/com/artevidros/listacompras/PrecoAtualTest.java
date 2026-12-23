package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-26 (T013): preço atual do cadastro, recálculo a cada chamada e nada gravado. FR-010 e FR-011. */
class PrecoAtualTest extends ListaComprasTesteBase {

    @Test
    void usaOPrecoAtualDoCadastroERecalculaAACadaChamada() throws Exception {
        long id = aprovadoPadrao();
        assertThat(linha(lista(id), "Temperado incolor 8mm").get("precoUnitario").decimalValue())
                .isEqualByComparingTo("380.00");
        jdbc.update("UPDATE materiais SET preco = 400.00 WHERE id = ?", vidroId);
        JsonNode l = linha(lista(id), "Temperado incolor 8mm");
        assertThat(l.get("precoUnitario").decimalValue()).isEqualByComparingTo("400.00");
        assertThat(l.get("subtotal").decimalValue()).isEqualByComparingTo("1460.00");
        estoque(marco, "1");
        assertThat(linha(lista(id), "Marco Suprema 25").get("emEstoque").decimalValue()).isEqualByComparingTo("1");
    }

    @Test
    void naoGravaNadaNoBancoNemEmDisco() throws Exception {
        long id = aprovadoPadrao();
        lista(id);
        long materiais = jdbc.queryForObject("SELECT count(*) FROM materiais", Long.class);
        long estoques = jdbc.queryForObject("SELECT count(*) FROM estoque_itens", Long.class);
        long movimentos = jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos", Long.class);
        lista(id);
        excelBruto(id, "");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Long.class)).isEqualTo(materiais);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_itens", Long.class)).isEqualTo(estoques);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos", Long.class)).isEqualTo(movimentos);
        assertThat(DIRETORIO.toFile().list((d, n) -> n.endsWith(".xlsx"))).isEmpty();
    }

    @Test
    void estoqueInativoNaoAbate() throws Exception {
        long id = aprovadoPadrao();
        estoque(marco, "2");
        jdbc.update("UPDATE estoque_itens SET ativo = false WHERE material_id = ?", marco);
        JsonNode l = linha(lista(id), "Marco Suprema 25");
        assertThat(l.get("emEstoque").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void chaveDesligadaIgnoraOEstoqueNaApi() throws Exception {
        long id = aprovadoPadrao();
        estoque(marco, "1");
        JsonNode l = linha(corpo(listaBruta(id, "?abaterEstoque=false")).get("dados"), "Marco Suprema 25");
        assertThat(l.get("emEstoque").decimalValue()).isEqualByComparingTo("0");
        assertThat(l.get("aComprar").decimalValue()).isEqualByComparingTo(l.get("necessario").decimalValue());
    }
}
