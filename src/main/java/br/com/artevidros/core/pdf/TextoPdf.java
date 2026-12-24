package br.com.artevidros.core.pdf;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.font.PDFont;

/** Utilitários de texto para PDFBox com fontes padrão: limpeza de caracteres, largura e quebra de linha. */
public final class TextoPdf {
    private TextoPdf() {}

    /** Troca por espaço o que for controle e por "?" o que a fonte não codifica (por exemplo emoji). */
    public static String limpo(PDFont fonte, String texto) {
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

    public static float largura(PDFont fonte, float tamanho, String texto) throws IOException {
        return fonte.getStringWidth(limpo(fonte, texto)) / 1000f * tamanho;
    }

    /** Quebra em espaços para caber na largura; palavra maior que a linha é partida. */
    public static List<String> quebrar(PDFont fonte, float tamanho, String texto, float max) throws IOException {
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
