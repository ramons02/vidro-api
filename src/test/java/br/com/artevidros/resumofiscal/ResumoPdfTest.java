package br.com.artevidros.resumofiscal;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.FormaPagamento;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.OrcamentoDTO.ItemDTO;
import br.com.artevidros.business.resumofiscal.FiscalProperties;
import br.com.artevidros.business.resumofiscal.ResumoFiscalMontador;
import br.com.artevidros.business.resumofiscal.ResumoFiscalPdfGerador;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** HU-29 (T007): rótulos, rodapé literal, A4 e muitos itens. FR-007, FR-011, CA-7 a CA-12, SC-002, SC-003. */
class ResumoPdfTest {
    private final ResumoFiscalPdfGerador gerador = new ResumoFiscalPdfGerador();
    private static final FiscalProperties FISCAL = new FiscalProperties("07.06.02", "Serviços de vidraçaria");

    static String texto(byte[] pdf) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(d).replaceAll("\\s+", " ");
        }
    }

    private byte[] gerar(int itens, boolean solicitar) throws IOException {
        List<ItemDTO> lista = new ArrayList<>();
        for (int i = 1; i <= itens; i++) {
            lista.add(MontagemTest.item(i, "Vidro temperado incolor 8mm com furos e recortes especiais " + i, 2, "100.00"));
        }
        String total = itens * 100 + ".00";
        OrcamentoDTO o = MontagemTest.orcamento(lista, total, "15.00", "5.00", String.valueOf(itens * 100 + 10) + ".00",
                FormaPagamento.PIX);
        return gerador.gerar(ResumoFiscalMontador.montar(o, MontagemTest.cliente("31988221010"), MontagemTest.vidracaria(),
                FISCAL, solicitar));
    }

    @Test
    void trazTodosOsRotulosDosBlocosEORodapeLiteral() throws IOException {
        String t = texto(gerar(2, true));
        assertThat(t).contains("Vidraçaria Exemplo", "CNPJ: 11.222.333/0001-81", "OS: #0007", "Data de conclusão: 20/12/2026",
                "Nota fiscal: Solicitada",
                "Dados do Tomador (Cliente)", "Nome / Razão Social: Maria Fernandes", "CPF / CNPJ: 529.982.247-25", "Endereço:",
                "Telefone: (31) 98822-1010",
                "Materiais / Produtos (base para NF-e)", "Item", "Descrição", "Qtd", "Valor unit.", "Subtotal",
                "Subtotal de Materiais", "R$ 200,00",
                "Mão de Obra / Serviços (base para NFS-e Nacional)", "07.06.02", "Subtotal de Serviços", "R$ 15,00",
                "Resumo Financeiro", "Total Materiais", "Total Serviços", "Desconto", "R$ 5,00", "Valor Total Geral",
                "R$ 210,00", "Forma de Pagamento: Pix");
        assertThat(t).contains("Documento auxiliar de controle interno e orçamento/execução de obra. "
                + "Não possui valor fiscal e não substitui a NF-e ou NFS-e.");
    }

    @Test
    void notaNaoSolicitada() throws IOException {
        assertThat(texto(gerar(1, false))).contains("Nota fiscal: Não solicitada");
    }

    @Test
    void quarentaItensContinuamEmVariasPaginasA4ComCabecalhoERodapeEmTodas() throws IOException {
        byte[] pdf = gerar(40, true);
        try (PDDocument d = Loader.loadPDF(pdf)) {
            assertThat(d.getNumberOfPages()).isGreaterThan(1);
            for (var p : d.getPages()) {
                assertThat(p.getMediaBox().getWidth()).isEqualTo(PDRectangle.A4.getWidth());
                assertThat(p.getMediaBox().getHeight()).isEqualTo(PDRectangle.A4.getHeight());
            }
            PDFTextStripper s = new PDFTextStripper();
            for (int i = 1; i <= d.getNumberOfPages(); i++) {
                s.setStartPage(i);
                s.setEndPage(i);
                assertThat(s.getText(d).replaceAll("\\s+", " ")).as("página " + i).contains("Não possui valor fiscal");
            }
            s.setStartPage(2);
            s.setEndPage(2);
            assertThat(s.getText(d)).contains("Valor unit.");
        }
        String t = texto(pdf);
        assertThat(t).contains("Valor Total Geral", "R$ 4.010,00", "Vidro temperado incolor 8mm com furos e recortes especiais 40");
    }
}
