package br.com.artevidros.business.resumofiscal;

import static br.com.artevidros.core.pdf.TextoPdf.largura;
import static br.com.artevidros.core.pdf.TextoPdf.limpo;
import static br.com.artevidros.core.pdf.TextoPdf.quebrar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

/**
 * PDF A4 do resumo fiscal (HU-29), em preto e branco, gerado em memória. A tabela de materiais continua na página
 * seguinte com o cabeçalho repetido; o rodapé sai em todas as páginas.
 */
@Component
public class ResumoFiscalPdfGerador {
    public static final String RODAPE = "Documento auxiliar de controle interno e orçamento/execução de obra. "
            + "Não possui valor fiscal e não substitui a NF-e ou NFS-e.";

    private static final float MARGEM = 40f;
    private static final float LARGURA = PDRectangle.A4.getWidth();
    private static final float ALTURA = PDRectangle.A4.getHeight();
    private static final float UTIL = LARGURA - 2 * MARGEM;
    private static final float LIMITE_INFERIOR = 62f;
    private static final float[] COLUNAS = {28f, 245f, 35f, 80f, 87f};
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormatSymbols BR = new DecimalFormatSymbols(Locale.forLanguageTag("pt-BR"));

    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] gerar(ResumoFiscalDTO r) throws IOException {
        try (Pagina p = new Pagina(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            p.desenhar(r);
            p.fecharEscrita();
            p.rodapes();
            p.doc.save(saida);
            return saida.toByteArray();
        }
    }

    static String dinheiro(BigDecimal v) {
        return "R$ " + new DecimalFormat("#,##0.00", BR).format(v);
    }

    /** Estado de desenho de um documento. */
    private final class Pagina implements AutoCloseable {
        final PDDocument doc = new PDDocument();
        PDPageContentStream cs;
        float y;

        void desenhar(ResumoFiscalDTO r) throws IOException {
            nova();
            cabecalho(r);
            secao("Dados do Tomador (Cliente)");
            campo("Nome / Razão Social", r.tomador().nome());
            campo("CPF / CNPJ", r.tomador().documento());
            campo("Endereço", r.tomador().endereco());
            campo("Telefone", r.tomador().telefone());

            secao("Materiais / Produtos (base para NF-e)");
            tabela(r.materiais());
            totalLinha("Subtotal de Materiais", r.subtotalMateriais());

            secao("Mão de Obra / Serviços (base para NFS-e Nacional)");
            campo("Descrição do serviço", r.servico().descricao());
            campo("Código de serviço", r.servico().codigo() + " - " + r.servico().codigoDescricao());
            totalLinha("Subtotal de Serviços", r.servico().subtotal());

            secao("Resumo Financeiro");
            totalLinha("Total Materiais", r.subtotalMateriais());
            totalLinha("Total Serviços", r.servico().subtotal());
            totalLinha("Desconto", r.desconto());
            garantir(24);
            y -= 4;
            linhaHorizontal(1.2f);
            y -= 14;
            totalLinhaNegrito("Valor Total Geral", dinheiro(r.valorTotal()));
            campo("Forma de Pagamento", r.formaPagamento());
        }

        private void cabecalho(ResumoFiscalDTO r) throws IOException {
            texto(negrito, 14, MARGEM, y, r.vidracaria().nome());
            direita(negrito, 11, LARGURA - MARGEM, y, "RESUMO DE EXECUÇÃO DE OBRA");
            y -= 14;
            texto(normal, 9, MARGEM, y, "CNPJ: " + r.vidracaria().cnpj());
            direita(normal, 9, LARGURA - MARGEM, y, "OS: " + r.numeroOs());
            y -= 12;
            texto(normal, 9, MARGEM, y, r.vidracaria().endereco());
            direita(normal, 9, LARGURA - MARGEM, y, "Data de conclusão: " + DATA.format(r.dataConclusao()));
            y -= 12;
            texto(normal, 9, MARGEM, y, r.vidracaria().contato());
            direita(normal, 9, LARGURA - MARGEM, y, "Nota fiscal: " + (r.solicitarNf() ? "Solicitada" : "Não solicitada"));
            y -= 10;
            linhaHorizontal(1.5f);
            y -= 8;
        }

        private void secao(String titulo) throws IOException {
            garantir(60);
            y -= 10;
            texto(negrito, 10, MARGEM, y, titulo);
            y -= 4;
            linhaHorizontal(0.6f);
            y -= 12;
        }

        private void campo(String rotulo, String valor) throws IOException {
            String prefixo = rotulo + ": ";
            float w = largura(negrito, 9.5f, prefixo);
            List<String> linhas = quebrar(normal, 9.5f, valor, UTIL - w);
            garantir(13);
            texto(negrito, 9.5f, MARGEM, y, prefixo);
            for (int i = 0; i < Math.max(1, linhas.size()); i++) {
                if (i > 0) {
                    garantir(13);
                }
                if (!linhas.isEmpty()) {
                    texto(normal, 9.5f, MARGEM + w, y, linhas.get(i));
                }
                y -= 13;
            }
        }

        private void totalLinha(String rotulo, BigDecimal valor) throws IOException {
            garantir(14);
            texto(normal, 9.5f, MARGEM, y, rotulo);
            direita(normal, 9.5f, LARGURA - MARGEM, y, dinheiro(valor));
            y -= 13;
        }

        private void totalLinhaNegrito(String rotulo, String valor) throws IOException {
            texto(negrito, 11, MARGEM, y, rotulo);
            direita(negrito, 11, LARGURA - MARGEM, y, valor);
            y -= 18;
        }

        private void tabela(List<ResumoFiscalDTO.Material> itens) throws IOException {
            cabecalhoTabela();
            for (ResumoFiscalDTO.Material m : itens) {
                List<String> desc = quebrar(normal, 9, m.descricao(), COLUNAS[1] - 8);
                float altura = Math.max(1, desc.size()) * 11f + 4;
                if (y - altura < LIMITE_INFERIOR) {
                    nova();
                    cabecalhoTabela();
                }
                float x = MARGEM;
                texto(normal, 9, x + 3, y, String.valueOf(m.item()));
                x += COLUNAS[0];
                for (int i = 0; i < desc.size(); i++) {
                    texto(normal, 9, x + 3, y - i * 11f, desc.get(i));
                }
                x += COLUNAS[1];
                direita(normal, 9, x + COLUNAS[2] - 4, y, String.valueOf(m.quantidade()));
                x += COLUNAS[2];
                direita(normal, 9, x + COLUNAS[3] - 4, y, dinheiro(m.valorUnitario()));
                x += COLUNAS[3];
                direita(normal, 9, x + COLUNAS[4] - 3, y, dinheiro(m.subtotal()));
                y -= altura;
                cs.setStrokingColor(java.awt.Color.GRAY);
                cs.setLineWidth(0.3f);
                cs.moveTo(MARGEM, y + 8);
                cs.lineTo(LARGURA - MARGEM, y + 8);
                cs.stroke();
            }
            y -= 2;
        }

        private void cabecalhoTabela() throws IOException {
            String[] nomes = {"Item", "Descrição", "Qtd", "Valor unit.", "Subtotal"};
            float x = MARGEM;
            for (int i = 0; i < nomes.length; i++) {
                if (i >= 2) {
                    direita(negrito, 9, x + COLUNAS[i] - (i == 4 ? 3 : 4), y, nomes[i]);
                } else {
                    texto(negrito, 9, x + 3, y, nomes[i]);
                }
                x += COLUNAS[i];
            }
            y -= 5;
            linhaHorizontal(0.8f);
            y -= 12;
        }

        private void garantir(float necessario) throws IOException {
            if (y - necessario < LIMITE_INFERIOR) {
                nova();
            }
        }

        private void nova() throws IOException {
            fecharEscrita();
            PDPage pagina = new PDPage(PDRectangle.A4);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
            y = ALTURA - MARGEM - 8;
        }

        void fecharEscrita() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }

        void rodapes() throws IOException {
            List<String> linhas = quebrar(normal, 7, RODAPE, UTIL);
            for (PDPage pagina : doc.getPages()) {
                try (PDPageContentStream c = new PDPageContentStream(doc, pagina, PDPageContentStream.AppendMode.APPEND,
                        true)) {
                    c.setStrokingColor(java.awt.Color.BLACK);
                    c.setLineWidth(0.5f);
                    c.moveTo(MARGEM, 44);
                    c.lineTo(LARGURA - MARGEM, 44);
                    c.stroke();
                    float yy = 34;
                    for (String l : linhas) {
                        escrever(c, normal, 7, MARGEM, yy, l);
                        yy -= 9;
                    }
                }
            }
        }

        private void linhaHorizontal(float espessura) throws IOException {
            cs.setStrokingColor(java.awt.Color.BLACK);
            cs.setLineWidth(espessura);
            cs.moveTo(MARGEM, y);
            cs.lineTo(LARGURA - MARGEM, y);
            cs.stroke();
        }

        private void texto(PDFont f, float t, float x, float yy, String s) throws IOException {
            escrever(cs, f, t, x, yy, s);
        }

        private void direita(PDFont f, float t, float xDireito, float yy, String s) throws IOException {
            escrever(cs, f, t, xDireito - largura(f, t, s), yy, s);
        }

        private void escrever(PDPageContentStream c, PDFont f, float t, float x, float yy, String s) throws IOException {
            c.beginText();
            c.setFont(f, t);
            c.setNonStrokingColor(java.awt.Color.BLACK);
            c.newLineAtOffset(x, yy);
            c.showText(limpo(f, s));
            c.endText();
        }

        @Override
        public void close() throws IOException {
            fecharEscrita();
            doc.close();
        }
    }
}
