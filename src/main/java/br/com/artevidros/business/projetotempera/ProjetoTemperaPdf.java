package br.com.artevidros.business.projetotempera;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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
import org.springframework.stereotype.Component;

/**
 * Projeto técnico do fornecedor em PDF A4 (HU-16): logo e dados da Arte Vidros, número do orçamento, cliente, lista de
 * peças com medida, espessura, lapidação e furos, observações e área total. Nenhum dado é gravado no servidor.
 */
@Component
public class ProjetoTemperaPdf {
    private static final String SLOGAN = "Tudo em vidros em um só lugar";
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private static final Color INDIGO = new Color(0x10, 0x00, 0x72);
    private static final Color CIANO = new Color(0x27, 0xB4, 0xD8);
    private static final Color CINZA = new Color(0x55, 0x55, 0x55);
    private static final Color LINHA = new Color(0xD9, 0xD9, 0xE6);

    private static final float MARGEM = 50f;
    private static final float LARGURA = PDRectangle.A4.getWidth();
    private static final float ALTURA = PDRectangle.A4.getHeight();
    private static final float DIREITA = LARGURA - MARGEM;
    private static final float RODAPE = 60f;
    /** Posição x de cada coluna: peça, quantidade, medida, espessura, lapidação, furos e área (alinhada à direita). */
    private static final float[] COL = {MARGEM + 6, 190, 222, 312, 350, 405, DIREITA - 6};
    private static final float LARGURA_PECA = 130f;
    private static final float LARGURA_FUROS = 80f;

    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] gerar(ProjetoTemperaDTO projeto, ProjetoTemperaDTO.Grupo grupo) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            Folha folha = new Folha(doc, logo(doc), projeto, grupo);
            folha.cabecalho();
            folha.tabela();
            folha.total();
            folha.fechar();
            rodapes(doc, projeto);
            doc.save(saida);
            return saida.toByteArray();
        }
    }

    private static PDImageXObject logo(PDDocument doc) throws IOException {
        try (InputStream in = ProjetoTemperaPdf.class.getResourceAsStream("/pdf/logo.png")) {
            if (in == null) {
                throw new IOException("Logo não encontrada.");
            }
            return PDImageXObject.createFromByteArray(doc, in.readAllBytes(), "logo");
        }
    }

    private void rodapes(PDDocument doc, ProjetoTemperaDTO p) throws IOException {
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

    static String medida(String cm) {
        return new BigDecimal(cm).setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    static String area(String m2) {
        return new BigDecimal(m2).setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " m²";
    }

    static String area4(String m2) {
        return new BigDecimal(m2).setScale(4, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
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

    /** Quebra o texto em linhas que cabem na largura; palavra maior que a linha é partida. */
    private List<String> quebrar(PDFont fonte, float tamanho, String texto, float max) throws IOException {
        List<String> linhas = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        for (String palavra : limpo(fonte, texto).trim().split("\\s+")) {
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

    /** Estado do desenho: página atual, cursor vertical e fluxo de conteúdo. */
    private final class Folha {
        private final PDDocument doc;
        private final PDImageXObject logo;
        private final ProjetoTemperaDTO projeto;
        private final ProjetoTemperaDTO.Grupo grupo;
        private PDPageContentStream cs;
        private float y;

        Folha(PDDocument doc, PDImageXObject logo, ProjetoTemperaDTO projeto, ProjetoTemperaDTO.Grupo grupo) {
            this.doc = doc;
            this.logo = logo;
            this.projeto = projeto;
            this.grupo = grupo;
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
            direita(cs, negrito, 14, INDIGO, DIREITA, ALTURA - MARGEM - 18, "Projeto para têmpera");
            direita(cs, normal, 9, CINZA, DIREITA, ALTURA - MARGEM - 33, "Orçamento " + projeto.numero());
            direita(cs, normal, 9, CINZA, DIREITA, ALTURA - MARGEM - 45,
                    "Emitido em " + LocalDate.now(FUSO).format(DATA));
            y = ALTURA - MARGEM - 70;
            cs.setStrokingColor(INDIGO);
            cs.setLineWidth(2f);
            cs.moveTo(MARGEM, y);
            cs.lineTo(DIREITA, y);
            cs.stroke();
            y -= 24;
            texto(cs, negrito, 9, CIANO, MARGEM, y, "FORNECEDOR");
            y -= 14;
            String fornecedor = grupo.fornecedor() == null ? "Sem fornecedor" : grupo.fornecedor().nome();
            texto(cs, negrito, 12, INDIGO, MARGEM, y, fornecedor);
            y -= 20;
            texto(cs, negrito, 9, CIANO, MARGEM, y, "CLIENTE");
            y -= 14;
            texto(cs, negrito, 12, INDIGO, MARGEM, y, projeto.cliente() == null ? "" : projeto.cliente());
            y -= 28;
        }

        private void continuacao() throws IOException {
            novaPagina();
            texto(cs, negrito, 11, INDIGO, MARGEM, ALTURA - MARGEM - 8,
                    "Projeto para têmpera " + projeto.numero() + " (continuação)");
            y = ALTURA - MARGEM - 34;
            cabecalhoTabela();
        }

        private void garantir(float necessario) throws IOException {
            if (y - necessario < RODAPE) {
                continuacao();
            }
        }

        private void cabecalhoTabela() throws IOException {
            cs.setNonStrokingColor(INDIGO);
            cs.addRect(MARGEM, y - 6, LARGURA - 2 * MARGEM, 20);
            cs.fill();
            texto(cs, negrito, 8, Color.WHITE, COL[0], y, "PEÇA");
            texto(cs, negrito, 8, Color.WHITE, COL[1], y, "QTD");
            texto(cs, negrito, 8, Color.WHITE, COL[2], y, "MEDIDA (CM)");
            texto(cs, negrito, 8, Color.WHITE, COL[3], y, "ESP. (MM)");
            texto(cs, negrito, 8, Color.WHITE, COL[4], y, "LAPIDAÇÃO");
            texto(cs, negrito, 8, Color.WHITE, COL[5], y, "FUROS");
            direita(cs, negrito, 8, Color.WHITE, COL[6], y, "ÁREA (M²)");
            y -= 24;
        }

        void tabela() throws IOException {
            cabecalhoTabela();
            for (ProjetoTemperaDTO.Peca p : grupo.pecas()) {
                List<String> nome = quebrar(negrito, 9, p.peca(), LARGURA_PECA);
                List<String> tipo = quebrar(normal, 8, p.tipoVidro() == null ? "" : p.tipoVidro(), LARGURA_PECA);
                String furos = p.furosQuantidade() == 0 ? "Sem furos"
                        : p.furosQuantidade() + " de " + medida(p.furoDiametroMm()) + " mm";
                List<String> furosLinhas = quebrar(normal, 9, furos, LARGURA_FUROS);
                List<String> obs = p.observacao() == null ? List.of()
                        : quebrar(normal, 8, "Obs.: " + p.observacao(), DIREITA - MARGEM - 12);
                float altura = Math.max(nome.size() * 12f + tipo.size() * 10f, furosLinhas.size() * 12f)
                        + obs.size() * 10f + 12f;
                garantir(altura);
                float topo = y;
                for (String l : nome) {
                    texto(cs, negrito, 9, Color.BLACK, COL[0], y, l);
                    y -= 12;
                }
                for (String l : tipo) {
                    texto(cs, normal, 8, CINZA, COL[0], y, l);
                    y -= 10;
                }
                float fim = y;
                texto(cs, normal, 9, Color.BLACK, COL[1], topo, String.valueOf(p.quantidade()));
                texto(cs, normal, 9, Color.BLACK, COL[2], topo, medida(p.larguraCm()) + " x " + medida(p.alturaCm()));
                texto(cs, normal, 9, Color.BLACK, COL[3], topo, String.valueOf(p.espessuraMm()));
                texto(cs, normal, 9, Color.BLACK, COL[4], topo, Lapidacao.valueOf(p.lapidacao()).rotulo());
                float yf = topo;
                for (String l : furosLinhas) {
                    texto(cs, normal, 9, Color.BLACK, COL[5], yf, l);
                    yf -= 12;
                }
                direita(cs, normal, 9, Color.BLACK, COL[6], topo, area4(p.areaM2()));
                y = Math.min(fim, yf);
                for (String l : obs) {
                    texto(cs, normal, 8, CINZA, COL[0], y, l);
                    y -= 10;
                }
                y -= 2;
                cs.setStrokingColor(LINHA);
                cs.setLineWidth(0.5f);
                cs.moveTo(MARGEM, y);
                cs.lineTo(DIREITA, y);
                cs.stroke();
                y -= 12;
            }
        }

        void total() throws IOException {
            garantir(40);
            y -= 4;
            float rotulo = DIREITA - 200;
            cs.setNonStrokingColor(CIANO);
            cs.addRect(rotulo - 6, y - 8, DIREITA - rotulo + 6, 26);
            cs.fill();
            texto(cs, negrito, 11, INDIGO, rotulo, y, "Área total: " + area(grupo.areaTotalM2()));
        }
    }
}
