package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.dhatim.fastexcel.reader.Cell;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-26 (T014): o .xlsx traz as mesmas linhas e totais da lista, com números e não texto. FR-006, CA-5, SC-004. */
class ExcelExportTest extends ListaComprasTesteBase {
    private static final String TIPO = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private List<Row> linhas(MvcResult r) throws Exception {
        try (ReadableWorkbook wb = new ReadableWorkbook(new ByteArrayInputStream(r.getResponse().getContentAsByteArray()))) {
            assertThat(wb.getFirstSheet().getName()).isEqualTo("Lista de compras");
            return new ArrayList<>(wb.getFirstSheet().read());
        }
    }

    private static String texto(Row r, int c) {
        return r.getCellText(c);
    }

    private static BigDecimal numero(Row r, int c) {
        Cell cel = r.getCell(c);
        assertThat(cel.getType()).as("coluna " + c + " deve ser número").isEqualTo(org.dhatim.fastexcel.reader.CellType.NUMBER);
        return r.getCellAsNumber(c).orElseThrow();
    }

    private static Row achar(List<Row> rows, int coluna, String valor) {
        return rows.stream().filter(r -> valor.equals(r.getCellText(coluna))).findFirst().orElseThrow();
    }

    @Test
    void cabecalhosHttpENomeDoArquivo() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = excelBruto(id, "");
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo(TIPO);
        assertThat(r.getResponse().getHeader("Content-Disposition")).isEqualTo(
                "attachment; filename=\"lista-compras-orcamento-0001.xlsx\"");
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
    }

    @Test
    void linhasETotaisIguaisAosDaLista() throws Exception {
        long id = aprovadoPadrao();
        estoque(marco, "1");
        JsonNode lista = lista(id);
        List<Row> rows = linhas(excelBruto(id, ""));

        assertThat(texto(rows.get(0), 0)).isEqualTo("Arte Vidros");
        assertThat(texto(rows.get(1), 0)).isEqualTo("Lista de compras do orçamento nº 0001");
        assertThat(texto(rows.get(2), 0)).matches("Gerada em \\d{2}/\\d{2}/\\d{4}");
        Row cab = achar(rows, 0, "Fornecedor");
        assertThat(List.of(texto(cab, 1), texto(cab, 2), texto(cab, 3), texto(cab, 4), texto(cab, 5), texto(cab, 6), texto(cab, 7)))
                .containsExactly("Material", "Unidade", "Necessário", "Em estoque", "A comprar", "Preço unitário", "Subtotal");

        int conferidas = 0;
        for (JsonNode g : lista.get("grupos")) {
            String forn = g.get("fornecedorNome").asString();
            for (JsonNode i : g.get("itens")) {
                Row r = rows.stream().filter(x -> forn.equals(texto(x, 0)) && i.get("nome").asString().equals(texto(x, 1)))
                        .findFirst().orElseThrow();
                assertThat(texto(r, 2)).isEqualTo(i.get("unidade").asString());
                assertThat(numero(r, 3)).isEqualByComparingTo(i.get("necessario").decimalValue());
                assertThat(numero(r, 4)).isEqualByComparingTo(i.get("emEstoque").decimalValue());
                assertThat(numero(r, 5)).isEqualByComparingTo(i.get("aComprar").decimalValue());
                assertThat(numero(r, 6)).isEqualByComparingTo(i.get("precoUnitario").decimalValue());
                assertThat(numero(r, 7)).isEqualByComparingTo(i.get("subtotal").decimalValue());
                conferidas++;
            }
            Row total = rows.stream().filter(x -> forn.equals(texto(x, 0)) && "Total do fornecedor".equals(texto(x, 1)))
                    .findFirst().orElseThrow();
            assertThat(numero(total, 7)).isEqualByComparingTo(g.get("total").decimalValue());
        }
        assertThat(conferidas).isEqualTo(4);
        Row geral = achar(rows, 0, "Total geral");
        assertThat(numero(geral, 7)).isEqualByComparingTo(lista.get("totalGeral").decimalValue());
    }

    @Test
    void semAbaterEstoqueAsColunasEmEstoqueEAComprarSaem() throws Exception {
        long id = aprovadoPadrao();
        JsonNode lista = corpo(listaBruta(id, "?abaterEstoque=false")).get("dados");
        List<Row> rows = linhas(excelBruto(id, "?abaterEstoque=false"));
        Row cab = achar(rows, 0, "Fornecedor");
        assertThat(List.of(texto(cab, 1), texto(cab, 2), texto(cab, 3), texto(cab, 4), texto(cab, 5)))
                .containsExactly("Material", "Unidade", "Necessário", "Preço unitário", "Subtotal");
        Row geral = achar(rows, 0, "Total geral");
        assertThat(numero(geral, 5)).isEqualByComparingTo(lista.get("totalGeral").decimalValue());
    }
}
