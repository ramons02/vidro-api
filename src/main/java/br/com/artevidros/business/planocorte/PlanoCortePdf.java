package br.com.artevidros.business.planocorte;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

/**
 * Plano de corte em PDF A4 (HU-17): logo e dados da Arte Vidros, número do orçamento, cliente, folgas, barras com uso e
 * sobra, peças com medida e ângulo. Mostra as mesmas barras e peças da tela. Nenhum dado é gravado no servidor.
 */
@Component
public class PlanoCortePdf {
    private static final String SLOGAN = "Tudo em vidros em um só lugar";
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private static final Color INDIGO = new Color(0x10, 0x00, 0x72);
    private static final Color CIANO = new Color(0x27, 0xB4, 0xD8);
    private static final Color CINZA = new Color(0x55, 0x55, 0x55);
    private static final Color LINHA = new Color(0xD9, 0xD9, 0xE6);
    private static final Color FUNDO = new Color(0xEE, 0xF3, 0xF8);

    private static final float MARGEM = 50f;
    private static final float LARGURA = PDRectangle.A4.getWidth();
    private static final float ALTURA = PDRectangle.A4.getHeight();
    private static final float DIREITA = LARGURA - MARGEM;
    private static final float RODAPE = 60f;
    private static final float COL_MEDIDA = 330f;
    private static final float COL_ANGULO = DIREITA - 6;

    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] gerar(PlanoCorteDTO plano) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            Folha folha = new Folha(doc, logo(doc), plano);
            folha.cabecalho();
            folha.folgas();
            folha.grupos();
            folha.fechar();
            rodapes(doc, plano);
            doc.save(saida);
            return saida.toByteArray();
        }
    }

    private static PDImageXObject logo(PDDocument doc) throws IOException {
        try (InputStream in = PlanoCortePdf.class.getResourceAsStream("/pdf/logo.png")) {
            if (in == null) {
                throw new IOException("Logo não encontrada.");
            }
            return PDImageXObject.createFromByteArray(doc, in.readAllBytes(), "logo");
        }
    }

    private void rodapes(PDDocument doc, PlanoCorteDTO p) throws IOException {
        int total = doc.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            try (PDPageContentStream cs = new PDPageContentStream(doc, doc.getPage(i),
                    PDPageContentStream.AppendMode.APPEND, true)) {
                cs.setStrokingColor(CIANO);
                cs.setLineWidth(1.5f);
                cs.moveTo(MARGEM, 48);
                cs.lineTo(DIREITA, 48);
                cs.stroke();
                texto(cs, normal, 8, CINZA, MARGEM, 34, "Arte Vidros - " + SLOGAN);
                direita(cs, normal, 8, CINZA, DIREITA, 34,
                        "Orçamento " + p.numero() + " - página " + (i + 1) + " de " + total);
            }
        }
    }

    // ----- formatos -----

    static String cm(String valor) {
        return new BigDecimal(valor).setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    static String metros(String valor) {
        return new BigDecimal(valor).setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " m";
    }

    // ----- desenho de texto -----

    private String limpo(PDFont fonte, String texto) {
        StringBuilder sb = new StringBuilder();
        texto.codePoints().forEach(cp -> {
            String c = Character.isISOControl(cp) ? " " : new String(Character.toChars(cp));
            try {
                fonte.encode(c);
                sb.append(c);
            } catch (IOException | IllegalArgumentException e) {
                sb.append('?');
            }
        });
        return sb.toString();
    }

    private float largura(PDFont fonte, float tamanho, String texto) throws IOException {
        return fonte.getStringWidth(limpo(fonte, texto)) / 1000f * tamanho;
    }

    /** Corta o texto (com reticências) para caber na largura. */
    private String ajustar(PDFont fonte, float tamanho, String texto, float max) throws IOException {
        String t = limpo(fonte, texto);
        if (largura(fonte, tamanho, t) <= max) {
            return t;
        }
        int fim = t.length();
        while (fim > 1 && largura(fonte, tamanho, t.substring(0, fim) + "...") > max) {
            fim--;
        }
        return t.substring(0, fim) + "...";
    }

    private void texto(PDPageContentStream cs, PDFont fonte, float tamanho, Color cor, float x, float y, String t)
            throws IOException {
        cs.beginText();
        cs.setFont(fonte, tamanho);
        cs.setNonStrokingColor(cor);
        cs.newLineAtOffset(x, y);
        cs.showText(limpo(fonte, t));
        cs.endText();
    }

    private void direita(PDPageContentStream cs, PDFont fonte, float tamanho, Color cor, float xDireito, float y,
            String t) throws IOException {
        texto(cs, fonte, tamanho, cor, xDireito - largura(fonte, tamanho, t), y, t);
    }

    /** Estado do desenho: página atual, cursor vertical e fluxo de conteúdo. */
    private final class Folha {
        private final PDDocument doc;
        private final PDImageXObject logo;
        private final PlanoCorteDTO plano;
        private PDPageContentStream cs;
        private float y;

        Folha(PDDocument doc, PDImageXObject logo, PlanoCorteDTO plano) {
            this.doc = doc;
            this.logo = logo;
            this.plano = plano;
        }

        private void novaPagina() throws IOException {
            fechar();
            PDPage pagina = new PDPage(PDRectangle.A4);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
        }

        void fechar() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }

        void cabecalho() throws IOException {
            novaPagina();
            cs.drawImage(logo, MARGEM, ALTURA - MARGEM - 46, 46, 46);
            texto(cs, negrito, 20, INDIGO, MARGEM + 58, ALTURA - MARGEM - 20, "Arte Vidros");
            texto(cs, normal, 9, CIANO, MARGEM + 58, ALTURA - MARGEM - 36, SLOGAN);
            direita(cs, negrito, 14, INDIGO, DIREITA, ALTURA - MARGEM - 18, "Plano de corte");
            direita(cs, normal, 9, CINZA, DIREITA, ALTURA - MARGEM - 33, "Orçamento " + plano.numero());
            direita(cs, normal, 9, CINZA, DIREITA, ALTURA - MARGEM - 45, "Emitido em " + LocalDate.now(FUSO).format(DATA));
            y = ALTURA - MARGEM - 70;
            cs.setStrokingColor(INDIGO);
            cs.setLineWidth(2f);
            cs.moveTo(MARGEM, y);
            cs.lineTo(DIREITA, y);
            cs.stroke();
            y -= 24;
            texto(cs, negrito, 9, CIANO, MARGEM, y, "CLIENTE");
            y -= 14;
            texto(cs, negrito, 12, INDIGO, MARGEM, y, plano.cliente() == null ? "" : plano.cliente());
            y -= 24;
        }

        private void continuacao() throws IOException {
            novaPagina();
            texto(cs, negrito, 11, INDIGO, MARGEM, ALTURA - MARGEM - 8, "Plano de corte " + plano.numero() + " (continuação)");
            y = ALTURA - MARGEM - 34;
        }

        private void garantir(float necessario) throws IOException {
            if (y - necessario < RODAPE) {
                continuacao();
            }
        }

        void folgas() throws IOException {
            texto(cs, negrito, 9, CIANO, MARGEM, y, "PARÂMETROS");
            y -= 14;
            texto(cs, normal, 10, Color.BLACK, MARGEM, y, "Barra de " + cm(plano.comprimentoBarraCm())
                    + " cm, perda de serra de " + cm(plano.perdaSerraCm()) + " cm, " + plano.totalBarras()
                    + " barras, total de perfil " + metros(plano.totalPerfilMetros()));
            y -= 16;
            for (PlanoCorteDTO.LinhaUsada l : plano.linhasUsadas()) {
                garantir(14);
                texto(cs, normal, 10, Color.BLACK, MARGEM, y, "Linha " + l.linha() + ": trespasse " + cm(l.trespasseCm())
                        + " cm, desconto de altura " + cm(l.descontoAlturaCm()) + " cm");
                y -= 14;
            }
            y -= 10;
        }

        void grupos() throws IOException {
            for (PlanoCorteDTO.Grupo g : plano.grupos()) {
                garantir(60);
                cs.setNonStrokingColor(INDIGO);
                cs.addRect(MARGEM, y - 6, DIREITA - MARGEM, 20);
                cs.fill();
                float maxTitulo = DIREITA - MARGEM - 130;
                texto(cs, negrito, 10, Color.WHITE, MARGEM + 6, y,
                        ajustar(negrito, 10, g.perfil() + " - " + g.cor(), maxTitulo));
                direita(cs, normal, 9, Color.WHITE, DIREITA - 6, y, g.totalPecas() + " peças, " + metros(g.totalMetros()));
                y -= 26;
                for (PlanoCorteDTO.Barra b : g.barras()) {
                    barra(b);
                }
                y -= 8;
            }
        }

        private void barra(PlanoCorteDTO.Barra b) throws IOException {
            garantir(16f + 13f * Math.min(b.pecas().size(), 3));
            cs.setNonStrokingColor(FUNDO);
            cs.addRect(MARGEM, y - 4, DIREITA - MARGEM, 16);
            cs.fill();
            texto(cs, negrito, 9, INDIGO, MARGEM + 6, y, "Barra " + b.numero());
            direita(cs, normal, 9, CINZA, DIREITA - 6, y, "Uso " + cm(b.usadoCm()) + " cm, sobra " + cm(b.sobraCm()) + " cm");
            y -= 16;
            for (PlanoCorteDTO.Peca p : b.pecas()) {
                garantir(13);
                texto(cs, normal, 9, Color.BLACK, MARGEM + 12, y, ajustar(normal, 9, p.peca(), COL_MEDIDA - MARGEM - 40));
                direita(cs, normal, 9, Color.BLACK, COL_MEDIDA + 50, y, cm(p.medidaCm()) + " cm");
                direita(cs, normal, 9, Color.BLACK, COL_ANGULO, y, p.angulo());
                y -= 13;
            }
            cs.setStrokingColor(LINHA);
            cs.setLineWidth(0.5f);
            cs.moveTo(MARGEM, y + 4);
            cs.lineTo(DIREITA, y + 4);
            cs.stroke();
            y -= 4;
        }
    }
}
