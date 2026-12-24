package br.com.artevidros.core.pdf;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/**
 * Documento A4 simples com PDFBox: cabeçalho com a logo, título, rótulos, parágrafos, linhas de assinatura e rodapé
 * com a página. Quebra linhas e páginas sem cortar texto. Cada instância gera um único arquivo, em memória.
 */
public final class DocumentoPdf {
    /** Aviso curto de privacidade dos documentos com dado pessoal (HU-32, FR-022): finalidade e canal do titular. */
    public static final String AVISO_PRIVACIDADE = "Seus dados pessoais são usados só para elaborar e cumprir este documento (LGPD)."
            + " Para exercer seus direitos de titular, fale com a Arte Vidros.";
    public static final String SLOGAN = "Tudo em vidros em um só lugar";

    private static final Color INDIGO = new Color(0x10, 0x00, 0x72);
    private static final Color CIANO = new Color(0x27, 0xB4, 0xD8);
    private static final Color CINZA = new Color(0x55, 0x55, 0x55);
    private static final float MARGEM = 50f;
    private static final float LARGURA = PDRectangle.A4.getWidth();
    private static final float ALTURA = PDRectangle.A4.getHeight();
    private static final float LARGURA_UTIL = LARGURA - 2 * MARGEM;
    private static final float RODAPE = 60f;

    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final PDDocument doc = new PDDocument();
    private final String nomeEmpresa;
    private final String rotuloRodape;
    private boolean comAvisoPrivacidade;
    private PDImageXObject logo;
    private PDPageContentStream cs;
    private float y;

    /** {@code rotuloRodape} identifica o documento no rodapé, por exemplo "Contrato 0144". */
    public DocumentoPdf(String nomeEmpresa, String rotuloRodape) {
        this.nomeEmpresa = nomeEmpresa;
        this.rotuloRodape = rotuloRodape;
    }

    /** Inclui o aviso de privacidade no rodapé de todas as páginas. */
    public DocumentoPdf avisoPrivacidade() {
        this.comAvisoPrivacidade = true;
        return this;
    }

    /** Primeira página: logo, nome da empresa, slogan, título e uma linha de detalhe à direita. */
    public DocumentoPdf cabecalho(String titulo, String detalhe) throws IOException {
        try (InputStream in = DocumentoPdf.class.getResourceAsStream("/pdf/logo.png")) {
            if (in == null) {
                throw new IOException("Logo não encontrada.");
            }
            logo = PDImageXObject.createFromByteArray(doc, in.readAllBytes(), "logo");
        }
        novaPagina();
        cs.drawImage(logo, MARGEM, ALTURA - MARGEM - 46, 46, 46);
        texto(negrito, 20, INDIGO, MARGEM + 58, ALTURA - MARGEM - 20, nomeEmpresa);
        texto(normal, 9, CIANO, MARGEM + 58, ALTURA - MARGEM - 36, SLOGAN);
        direita(negrito, 16, INDIGO, LARGURA - MARGEM, ALTURA - MARGEM - 18, titulo);
        if (detalhe != null) {
            direita(normal, 9, CINZA, LARGURA - MARGEM, ALTURA - MARGEM - 33, detalhe);
        }
        y = ALTURA - MARGEM - 70;
        cs.setStrokingColor(INDIGO);
        cs.setLineWidth(2f);
        cs.moveTo(MARGEM, y);
        cs.lineTo(LARGURA - MARGEM, y);
        cs.stroke();
        y -= 26;
        return this;
    }

    /** Título de seção em caixa alta, na cor de destaque. */
    public DocumentoPdf secao(String rotulo) throws IOException {
        garantir(30);
        texto(negrito, 9, CIANO, MARGEM, y, rotulo.toUpperCase(java.util.Locale.ROOT));
        y -= 15;
        return this;
    }

    /** Linha "Rótulo: valor", com o rótulo em negrito; o valor quebra em várias linhas se for longo. */
    public DocumentoPdf campo(String rotulo, String valor) throws IOException {
        String prefixo = rotulo + ": ";
        float larguraPrefixo = largura(negrito, 11, prefixo);
        List<String> linhas = quebrar(normal, 11, valor, LARGURA_UTIL - larguraPrefixo);
        garantir(14);
        texto(negrito, 11, INDIGO, MARGEM, y, prefixo);
        for (int i = 0; i < Math.max(1, linhas.size()); i++) {
            if (i > 0) {
                garantir(14);
            }
            if (!linhas.isEmpty()) {
                texto(normal, 11, Color.BLACK, MARGEM + larguraPrefixo, y, linhas.get(i));
            }
            y -= 14;
        }
        return this;
    }

    /** Parágrafo corrido; {@code \n} quebra a linha e linha vazia deixa um espaço. */
    public DocumentoPdf paragrafo(String conteudo) throws IOException {
        for (String bloco : conteudo.split("\\R", -1)) {
            if (bloco.isBlank()) {
                y -= 8;
                continue;
            }
            for (String linha : quebrar(normal, 11, bloco, LARGURA_UTIL)) {
                garantir(15);
                texto(normal, 11, Color.BLACK, MARGEM, y, linha);
                y -= 15;
            }
        }
        return this;
    }

    public DocumentoPdf espaco(float pontos) {
        y -= pontos;
        return this;
    }

    /** Linhas de assinatura lado a lado (até duas), cada uma com o rótulo embaixo. */
    public DocumentoPdf assinaturas(String esquerda, String direita) throws IOException {
        garantir(90);
        y -= 50;
        float meio = LARGURA / 2;
        linha(MARGEM, meio - 20, y);
        texto(normal, 9, CINZA, MARGEM, y - 12, esquerda);
        if (direita != null) {
            linha(meio + 20, LARGURA - MARGEM, y);
            texto(normal, 9, CINZA, meio + 20, y - 12, direita);
        }
        y -= 30;
        return this;
    }

    /** Fecha o documento, desenha os rodapés e devolve os bytes. */
    public byte[] gerar() throws IOException {
        try (doc; ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            fechar();
            rodapes();
            doc.save(saida);
            return saida.toByteArray();
        }
    }

    private void rodapes() throws IOException {
        int total = doc.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            try (PDPageContentStream c = new PDPageContentStream(doc, doc.getPage(i),
                    PDPageContentStream.AppendMode.APPEND, true)) {
                c.setStrokingColor(CIANO);
                c.setLineWidth(1.5f);
                c.moveTo(MARGEM, 48);
                c.lineTo(LARGURA - MARGEM, 48);
                c.stroke();
                escrever(c, normal, 8, CINZA, MARGEM, 34, nomeEmpresa + " - " + SLOGAN);
                String dir = rotuloRodape + " - página " + (i + 1) + " de " + total;
                escrever(c, normal, 8, CINZA, LARGURA - MARGEM - largura(normal, 8, dir), 34, dir);
                if (comAvisoPrivacidade) {
                    escrever(c, normal, 6.5f, CINZA, MARGEM, 22, AVISO_PRIVACIDADE);
                }
            }
        }
    }

    // ----- páginas e desenho -----

    private void novaPagina() throws IOException {
        fechar();
        PDPage pagina = new PDPage(PDRectangle.A4);
        doc.addPage(pagina);
        cs = new PDPageContentStream(doc, pagina);
        y = ALTURA - MARGEM - 8;
    }

    private void fechar() throws IOException {
        if (cs != null) {
            cs.close();
            cs = null;
        }
    }

    private void garantir(float necessario) throws IOException {
        if (y - necessario < RODAPE) {
            novaPagina();
            texto(negrito, 11, INDIGO, MARGEM, y, nomeEmpresa + " (continuação)");
            y -= 26;
        }
    }

    private void linha(float de, float ate, float altura) throws IOException {
        cs.setStrokingColor(Color.BLACK);
        cs.setLineWidth(0.6f);
        cs.moveTo(de, altura);
        cs.lineTo(ate, altura);
        cs.stroke();
    }

    private void texto(PDFont fonte, float tamanho, Color cor, float x, float yy, String t) throws IOException {
        escrever(cs, fonte, tamanho, cor, x, yy, t);
    }

    private void direita(PDFont fonte, float tamanho, Color cor, float xDireito, float yy, String t) throws IOException {
        texto(fonte, tamanho, cor, xDireito - largura(fonte, tamanho, t), yy, t);
    }

    private void escrever(PDPageContentStream c, PDFont fonte, float tamanho, Color cor, float x, float yy, String t)
            throws IOException {
        c.beginText();
        c.setFont(fonte, tamanho);
        c.setNonStrokingColor(cor);
        c.newLineAtOffset(x, yy);
        c.showText(limpo(fonte, t));
        c.endText();
    }

    /** Troca por espaço o que for controle e por "?" o que a fonte não codifica (por exemplo emoji). */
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

    /** Quebra em espaços para caber na largura; palavra maior que a linha é partida. */
    private List<String> quebrar(PDFont fonte, float tamanho, String texto, float max) throws IOException {
        List<String> linhas = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        String limpo = limpo(fonte, texto).trim();
        if (limpo.isEmpty()) {
            return linhas;
        }
        for (String palavra : limpo.split("\\s+")) {
            String p = palavra;
            while (largura(fonte, tamanho, p) > max && p.length() > 1) {
                int corte = p.length() - 1;
                while (corte > 1 && largura(fonte, tamanho, p.substring(0, corte)) > max) {
                    corte--;
                }
                if (atual.length() > 0) {
                    linhas.add(atual.toString());
                    atual.setLength(0);
                }
                linhas.add(p.substring(0, corte));
                p = p.substring(corte);
            }
            String tentativa = atual.length() == 0 ? p : atual + " " + p;
            if (largura(fonte, tamanho, tentativa) <= max) {
                atual.setLength(0);
                atual.append(tentativa);
            } else {
                linhas.add(atual.toString());
                atual.setLength(0);
                atual.append(p);
            }
        }
        if (atual.length() > 0) {
            linhas.add(atual.toString());
        }
        return linhas;
    }
}
