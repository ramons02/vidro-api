package br.com.artevidros.core.pdf;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/**
 * Bloco curto de privacidade (HU-35) que fecha os documentos entregues ao cliente: controlador, finalidade, prazo de
 * guarda em termos gerais, canal do titular e o endereço do aviso completo. Só repete dados da empresa; nunca traz dado
 * pessoal do cliente. Linha sem informação (contato ou endereço do site) é omitida.
 */
public final class AvisoPrivacidadePdf {
    public static final String TITULO = "PRIVACIDADE (LGPD)";
    public static final String FINALIDADE = "Finalidade: elaborar o orçamento, executar o serviço contratado e cumprir"
            + " obrigações legais e fiscais.";
    public static final String GUARDA = "Guarda: pelo prazo exigido pela legislação fiscal e contratual.";

    private static final float TAMANHO = 7.5f;
    private static final float ENTRELINHA = 9.5f;
    private static final float PRIMEIRA_LINHA = 22f;
    private static final float FOLGA = 8f;

    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final EmpresaPdf empresa;

    public AvisoPrivacidadePdf(EmpresaPdf empresa) {
        this.empresa = empresa;
    }

    /** Parágrafos do aviso, na ordem em que saem: controlador, finalidade com guarda, e canal do titular com o site. */
    public List<String> paragrafos() {
        List<String> p = new ArrayList<>();
        String cnpj = empresa.cnpj() == null ? "" : ", " + (Character.isDigit(empresa.cnpj().charAt(0))
                ? "CNPJ " + empresa.cnpj() : empresa.cnpj());
        p.add("Controlador: " + empresa.nome() + cnpj + ".");
        p.add(FINALIDADE + " " + GUARDA);
        String contato = empresa.contatoParaPrivacidade();
        String direitos = contato == null ? "" : "Direitos do titular (LGPD, art. 18): fale com " + contato + ".";
        String completo = empresa.siteUrl() == null ? ""
                : "Aviso de privacidade completo em " + empresa.siteUrl() + "/privacidade";
        String ultimo = (direitos + " " + completo).trim();
        if (!ultimo.isEmpty()) {
            p.add(ultimo);
        }
        return p;
    }

    /** Linhas já quebradas para a largura. */
    private List<String> linhas(float largura) throws IOException {
        List<String> saida = new ArrayList<>();
        for (String par : paragrafos()) {
            saida.addAll(TextoPdf.quebrar(normal, TAMANHO, par, largura));
        }
        return saida;
    }

    /** Altura que o bloco ocupa para a largura dada: título, linhas e folga final. */
    public float altura(float largura) throws IOException {
        return PRIMEIRA_LINHA + (linhas(largura).size() - 1) * ENTRELINHA + FOLGA;
    }

    /** Desenha o bloco com o topo em {@code yTopo} e devolve a ordenada logo abaixo dele. */
    public float desenhar(PDPageContentStream cs, float x, float yTopo, float largura) throws IOException {
        cs.setStrokingColor(LayoutPdf.CIANO);
        cs.setLineWidth(0.8f);
        cs.moveTo(x, yTopo);
        cs.lineTo(x + largura, yTopo);
        cs.stroke();
        texto(cs, negrito, 7, LayoutPdf.CIANO, x, yTopo - 10, TITULO);
        float y = yTopo - PRIMEIRA_LINHA;
        for (String l : linhas(largura)) {
            texto(cs, normal, TAMANHO, LayoutPdf.CINZA, x, y, l);
            y -= ENTRELINHA;
        }
        return y + ENTRELINHA - FOLGA;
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
}
