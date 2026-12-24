package br.com.artevidros.core.pdf;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;

/**
 * Layout comum de todos os PDFs: marca d'água (desenho das camadas, vetorial, centralizado na folha e atrás do
 * conteúdo), cabeçalho (logo, nome, slogan, contato e dados do documento) e rodapé com a página. A marca d'água não tem
 * texto, então o texto do documento continua extraível.
 */
public final class LayoutPdf {
    public static final String SLOGAN = "Tudo em vidros em um só lugar";
    public static final Color INDIGO = new Color(0x10, 0x00, 0x72);
    public static final Color CIANO = new Color(0x27, 0xB4, 0xD8);
    public static final Color CINZA = new Color(0x55, 0x55, 0x55);

    static final float OPACIDADE_MARCA = 0.09f;
    private static final float LARGURA = PDRectangle.A4.getWidth();
    private static final float ALTURA = PDRectangle.A4.getHeight();
    private static final float LADO_LOGO = 46f;

    // Desenho das 3 camadas no espaço do logo (167 x 167, y para baixo), centrado na folha. Escala do modelo aprovado:
    // o desenho fica com cerca de 95 x 88 mm, dentro de um quadrado de 120 mm.
    private static final float[][] LOSANGO = {{83, 38}, {133, 62}, {83, 86}, {33, 62}};
    private static final float[][] CAMADA_MEIO = {{33, 82}, {83, 106}, {133, 82}};
    private static final float[][] CAMADA_BAIXO = {{33, 102}, {83, 126}, {133, 102}};
    private static final float[] CENTRO = {83f, 82f};
    private static final float ESCALA = 2.565f;
    private static final float ESPESSURA = 4.5f;
    private static final float RAIO = 7f;

    private LayoutPdf() {}

    // ----- página e marca d'água -----

    /** Cria uma página A4 já com a marca d'água; o conteúdo vem depois, por {@link #abrir}. */
    public static PDPage novaPagina(PDDocument doc) throws IOException {
        PDPage pagina = new PDPage(PDRectangle.A4);
        doc.addPage(pagina);
        marcaDagua(doc, pagina);
        return pagina;
    }

    /** Abre o fluxo de conteúdo por cima do que a página já tem (a marca d'água fica atrás). */
    public static PDPageContentStream abrir(PDDocument doc, PDPage pagina) throws IOException {
        return new PDPageContentStream(doc, pagina, PDPageContentStream.AppendMode.APPEND, true, true);
    }

    private static void marcaDagua(PDDocument doc, PDPage pagina) throws IOException {
        float s = ESCALA;
        float cx = LARGURA / 2;
        float cy = ALTURA / 2;
        try (PDPageContentStream c = abrir(doc, pagina)) {
            PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
            gs.setStrokingAlphaConstant(OPACIDADE_MARCA);
            gs.setNonStrokingAlphaConstant(OPACIDADE_MARCA);
            c.setGraphicsStateParameters(gs);
            c.setStrokingColor(INDIGO);
            c.setLineWidth(ESPESSURA * s);
            c.setLineCapStyle(1);
            c.setLineJoinStyle(1);
            arredondado(c, LOSANGO, true, s, cx, cy);
            arredondado(c, CAMADA_MEIO, false, s, cx, cy);
            arredondado(c, CAMADA_BAIXO, false, s, cx, cy);
            // furo central da camada de cima
            float ox = cx;
            float oy = cy - (63f - CENTRO[1]) * s;
            float rx = 10f * s;
            float ry = 4f * s;
            final float k = 0.5523f;
            c.moveTo(ox - rx, oy);
            c.curveTo(ox - rx, oy + k * ry, ox - k * rx, oy + ry, ox, oy + ry);
            c.curveTo(ox + k * rx, oy + ry, ox + rx, oy + k * ry, ox + rx, oy);
            c.curveTo(ox + rx, oy - k * ry, ox + k * rx, oy - ry, ox, oy - ry);
            c.curveTo(ox - k * rx, oy - ry, ox - rx, oy - k * ry, ox - rx, oy);
            c.closePath();
            c.stroke();
        }
    }

    /** Poligonal com os cantos arredondados (curva de Bézier por vértice); coordenadas do logo, y para baixo. */
    private static void arredondado(PDPageContentStream c, float[][] p, boolean fechado, float s, float cx, float cy)
            throws IOException {
        int n = p.length;
        float[][] q = new float[n][];
        for (int i = 0; i < n; i++) {
            q[i] = new float[] {cx + (p[i][0] - CENTRO[0]) * s, cy - (p[i][1] - CENTRO[1]) * s};
        }
        float r = RAIO * s;
        if (!fechado) {
            c.moveTo(q[0][0], q[0][1]);
        }
        for (int i = fechado ? 0 : 1; i < (fechado ? n : n - 1); i++) {
            float[] ant = q[(i + n - 1) % n];
            float[] v = q[i];
            float[] prox = q[(i + 1) % n];
            float[] a = rumo(v, ant, r);
            float[] b = rumo(v, prox, r);
            if (fechado && i == 0) {
                c.moveTo(a[0], a[1]);
            } else {
                c.lineTo(a[0], a[1]);
            }
            c.curveTo(v[0], v[1], v[0], v[1], b[0], b[1]);
        }
        if (fechado) {
            c.closePath();
        } else {
            c.lineTo(q[n - 1][0], q[n - 1][1]);
        }
        c.stroke();
    }

    /** Ponto a {@code dist} de {@code de} no rumo de {@code para}. */
    private static float[] rumo(float[] de, float[] para, float dist) {
        float dx = para[0] - de[0];
        float dy = para[1] - de[1];
        float len = (float) Math.hypot(dx, dy);
        return new float[] {de[0] + dx / len * dist, de[1] + dy / len * dist};
    }

    // ----- cabeçalho -----

    /**
     * Cabeçalho: logo, nome, slogan e contato à esquerda; título e linhas do documento à direita (até três); filete
     * índigo embaixo. Devolve a ordenada do filete. Linhas nulas ou vazias são ignoradas.
     */
    public static float cabecalho(PDDocument doc, PDPageContentStream cs, EmpresaPdf empresa, float margem,
            String titulo, String... linhas) throws IOException {
        PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        float direita = LARGURA - margem;
        float topo = ALTURA - margem;
        cs.drawImage(logo(doc), margem, topo - LADO_LOGO, LADO_LOGO, LADO_LOGO);
        float x = margem + LADO_LOGO + 12;

        float tamTitulo = 16;
        while (tamTitulo > 9 && TextoPdf.largura(negrito, tamTitulo, titulo) > 250) {
            tamTitulo -= 1;
        }
        float larguraTitulo = TextoPdf.largura(negrito, tamTitulo, titulo);
        float maxNome = direita - larguraTitulo - 16 - x;
        float tamanho = 20;
        while (tamanho > 11 && TextoPdf.largura(negrito, tamanho, empresa.nome()) > maxNome) {
            tamanho -= 1;
        }
        texto(cs, negrito, tamanho, INDIGO, x, topo - 18, empresa.nome());
        texto(cs, normal, 9, CINZA, x, topo - 31, SLOGAN);
        String contato = empresa.linhaContato();
        if (!contato.isEmpty()) {
            float ocupado = 0;
            int considerados = 0;
            for (String l : linhas) {
                if (l != null && !l.isBlank() && considerados++ < 2) {
                    ocupado = Math.max(ocupado, TextoPdf.largura(normal, 9, l));
                }
            }
            texto(cs, normal, 8, CINZA, x, topo - 43, ajustar(normal, 8, contato, direita - ocupado - 16 - x));
        }

        texto(cs, negrito, tamTitulo, INDIGO, direita - larguraTitulo, topo - 18, titulo);
        float yy = topo - 33;
        for (String l : linhas) {
            if (l == null || l.isBlank()) {
                continue;
            }
            texto(cs, normal, 9, CINZA, direita - TextoPdf.largura(normal, 9, l), yy, l);
            yy -= 12;
        }
        float filete = topo - 64;
        cs.setStrokingColor(INDIGO);
        cs.setLineWidth(3f);
        cs.moveTo(margem, filete);
        cs.lineTo(direita, filete);
        cs.stroke();
        return filete;
    }

    // ----- rodapé -----

    /**
     * Rodapé em todas as páginas: "Nome | slogan" à esquerda e "{rotulo} - página X de Y" à direita; {@code extras} saem
     * abaixo, em corpo pequeno. Chamar depois de fechar o fluxo da última página.
     */
    public static void rodapes(PDDocument doc, EmpresaPdf empresa, float margem, String rotulo, String... extras)
            throws IOException {
        PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        int total = doc.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            try (PDPageContentStream c = abrir(doc, doc.getPage(i))) {
                c.setStrokingColor(CIANO);
                c.setLineWidth(1.5f);
                c.moveTo(margem, 48);
                c.lineTo(LARGURA - margem, 48);
                c.stroke();
                texto(c, normal, 8, CINZA, margem, 34, empresa.nome() + " | " + SLOGAN);
                String pagina = "página " + (i + 1) + " de " + total;
                String dir = rotulo == null || rotulo.isBlank() ? "Página " + (i + 1) + " de " + total
                        : rotulo + " - " + pagina;
                texto(c, normal, 8, CINZA, LARGURA - margem - TextoPdf.largura(normal, 8, dir), 34, dir);
                float yy = 22;
                for (String e : extras) {
                    texto(c, normal, 6.5f, CINZA, margem, yy, e);
                    yy -= 9;
                }
            }
        }
    }

    // ----- apoio -----

    private static PDImageXObject logo(PDDocument doc) throws IOException {
        try (InputStream in = LayoutPdf.class.getResourceAsStream("/pdf/logo.png")) {
            if (in == null) {
                throw new IOException("Logo não encontrada.");
            }
            return PDImageXObject.createFromByteArray(doc, in.readAllBytes(), "logo");
        }
    }

    private static void texto(PDPageContentStream cs, PDFont fonte, float tamanho, Color cor, float x, float y,
            String t) throws IOException {
        cs.beginText();
        cs.setFont(fonte, tamanho);
        cs.setNonStrokingColor(cor);
        cs.newLineAtOffset(x, y);
        cs.showText(TextoPdf.limpo(fonte, t));
        cs.endText();
    }

    private static String ajustar(PDFont fonte, float tamanho, String texto, float max) throws IOException {
        String t = TextoPdf.limpo(fonte, texto);
        int fim = t.length();
        while (fim > 1 && TextoPdf.largura(fonte, tamanho, t.substring(0, fim)) > max) {
            fim--;
        }
        return fim == t.length() ? t : t.substring(0, fim);
    }
}
