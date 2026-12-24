package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.dto.GrupoFornecedorDTO;
import br.com.artevidros.business.listacompras.dto.LinhaListaComprasDTO;
import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.springframework.stereotype.Service;

/**
 * Monta o .xlsx da lista de compras (HU-26) na memória, sem gravar em disco. Células numéricas, sem dados pessoais do
 * cliente: só o número do orçamento identifica a obra.
 */
@Service
public class ExcelExportService {
    private static final String MOEDA = "\"R$\" #,##0.00";
    private static final String DECIMAL = "#,##0.00";
    private static final String INTEIRO = "#,##0";
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final ZoneId EMPRESA = ZoneId.of("America/Sao_Paulo");

    public byte[] gerar(ListaComprasDTO lista) throws IOException {
        boolean abater = lista.abaterEstoque();
        int colPreco = abater ? 6 : 4;
        int colSubtotal = colPreco + 1;
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Workbook wb = new Workbook(saida, "Arte Vidros", "1.0");
        Worksheet ws = wb.newWorksheet("Lista de compras");

        ws.value(0, 0, "Arte Vidros");
        ws.style(0, 0).bold().fontSize(14).set();
        ws.value(1, 0, "Lista de compras do orçamento nº " + lista.numero());
        ws.value(2, 0, "Gerada em " + LocalDate.now(EMPRESA).format(DATA));

        int r = 4;
        String[] cabecalho = abater
                ? new String[] {"Fornecedor", "Material", "Unidade", "Necessário", "Em estoque", "A comprar",
                    "Preço unitário", "Subtotal"}
                : new String[] {"Fornecedor", "Material", "Unidade", "Necessário", "Preço unitário", "Subtotal"};
        for (int c = 0; c < cabecalho.length; c++) {
            ws.value(r, c, cabecalho[c]);
            ws.style(r, c).bold().fillColor("E6E6F0").set();
        }
        r++;

        for (GrupoFornecedorDTO g : lista.grupos()) {
            for (LinhaListaComprasDTO i : g.itens()) {
                ws.value(r, 0, g.fornecedorNome());
                ws.value(r, 1, i.cadastrado() ? i.nome() : i.nome() + " (Material não cadastrado)");
                ws.value(r, 2, i.unidade());
                quantidade(ws, r, 3, i.necessario(), i.unidade());
                if (abater) {
                    quantidade(ws, r, 4, i.emEstoque(), i.unidade());
                    quantidade(ws, r, 5, i.aComprar(), i.unidade());
                }
                dinheiro(ws, r, colPreco, i.precoUnitario());
                dinheiro(ws, r, colSubtotal, i.subtotal());
                r++;
            }
            ws.value(r, 0, g.fornecedorNome());
            ws.value(r, 1, "Total do fornecedor");
            ws.style(r, 1).bold().set();
            dinheiro(ws, r, colSubtotal, g.total());
            ws.style(r, colSubtotal).bold().format(MOEDA).set();
            r++;
        }
        ws.value(r, 0, "Total geral");
        ws.style(r, 0).bold().set();
        dinheiro(ws, r, colSubtotal, lista.totalGeral());
        ws.style(r, colSubtotal).bold().format(MOEDA).set();

        ws.width(0, 30);
        ws.width(1, 44);
        ws.width(2, 10);
        for (int c = 3; c <= colSubtotal; c++) {
            ws.width(c, 16);
        }
        wb.finish();
        return saida.toByteArray();
    }

    private static void quantidade(Worksheet ws, int r, int c, BigDecimal v, String unidade) {
        ws.value(r, c, v);
        boolean inteiro = !"m²".equals(unidade) && v.scale() <= 0;
        ws.style(r, c).format(inteiro ? INTEIRO : DECIMAL).set();
    }

    private static void dinheiro(Worksheet ws, int r, int c, BigDecimal v) {
        ws.value(r, c, v);
        ws.style(r, c).format(MOEDA).set();
    }
}
