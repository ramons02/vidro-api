package br.com.artevidros.business.propostas;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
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
 * Gera o PDF da proposta em A4 com PDFBox (HU-13): logo, número, validade, cliente, itens, instalação e total, nas
 * cores da marca. Não imprime nenhum dado de contato do cliente.
 */
@Component
public class PropostaPdfGerador implements IPropostaPdfGerador {
    static final String AVISO_RASCUNHO = "Rascunho: valores sujeitos a alteração";
    static final String SLOGAN = "Tudo em vidros em um só lugar";

    private static final Color INDIGO = new Color(0x10, 0x00, 0x72);
    private static final Color CIANO = new Color(0x27, 0xB4, 0xD8);
    private static final Color CINZA = new Color(0x55, 0x55, 0x55);
    private static final Color LINHA = new Color(0xD9, 0xD9, 0xE6);

    private static final float MARGEM = 50f;
    private static final float LARGURA = PDRectangle.A4.getWidth();
    private static final float ALTURA = PDRectangle.A4.getHeight();
    private static final float COL_VALOR = LARGURA - MARGEM;
    private static final float LARGURA_DESCRICAO = 340f;
    private static final float RODAPE = 60f;
    private static final float ALTURA_TOTAIS = 140f;
    private static final float ALTURA_ASSINATURA = 170f;
    private static final float LADO_QR = 90f;
    private static final float ALTURA_QR = LADO_QR + 40f;

    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    @Override
    public byte[] gerar(PropostaDTO p) throws IOException {
        return montar(p, null, null);
    }

    @Override
    public byte[] gerar(PropostaDTO p, byte[] qrCodePng) throws IOException {
        return montar(p, null, qrCodePng);
    }

    @Override
    public byte[] gerarAssinada(PropostaDTO p, byte[] imagemPng) throws IOException {
        return gerarAssinada(p, imagemPng, null);
    }

    @Override
    public byte[] gerarAssinada(PropostaDTO p, byte[] imagemPng, byte[] qrCodePng) throws IOException {
        if (p.assinatura() == null || imagemPng == null || imagemPng.length == 0) {
            throw new IOException("Assinatura ausente.");
        }
        return montar(p, imagemPng, qrCodePng);
    }

    private byte[] montar(PropostaDTO p, byte[] imagemPng, byte[] qrCodePng) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            PDImageXObject logo = carregarLogo(doc);
            Folha folha = new Folha(doc, logo, p);
            folha.cabecalho(true);
            folha.dadosDoCliente();
            folha.tabela();
            folha.totais();
            if (qrCodePng != null && qrCodePng.length > 0) {
                folha.qrCode3d(qrCodePng);
            }
            if (imagemPng != null) {
                folha.assinatura(imagemPng);
            }
            folha.fechar();
            rodapes(doc, p);
            doc.save(saida);
            return saida.toByteArray();
        }
    }

    private static PDImageXObject carregarLogo(PDDocument doc) throws IOException {
        try (InputStream in = PropostaPdfGerador.class.getResourceAsStream("/pdf/logo.png")) {
            if (in == null) {
                throw new IOException("Logo não encontrada.");
            }
            return PDImageXObject.createFromByteArray(doc, in.readAllBytes(), "logo");
        }
    }

    private void rodapes(PDDocument doc, PropostaDTO p) throws IOException {
        int total = doc.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            try (PDPageContentStream cs = new PDPageContentStream(doc, doc.getPage(i),
                    PDPageContentStream.AppendMode.APPEND, true)) {
                cs.setStrokingColor(CIANO);
                cs.setLineWidth(1.5f);
                cs.moveTo(MARGEM, 48);
                cs.lineTo(LARGURA - MARGEM, 48);
                cs.stroke();
                String esquerda = "Arte Vidros - " + SLOGAN;
                String direita = "Proposta " + p.numeroFormatado() + " - página " + (i + 1) + " de " + total;
                texto(cs, normal, 8, CINZA, MARGEM, 34, esquerda);
                direita(cs, normal, 8, CINZA, COL_VALOR, 34, direita);
                texto(cs, normal, 6.5f, CINZA, MARGEM, 22, br.com.artevidros.core.pdf.DocumentoPdf.AVISO_PRIVACIDADE);
            }
        }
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

    /** Quebra o texto em linhas que cabem na largura, em espaços; palavra maior que a linha é partida. */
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
        private final PropostaDTO p;
        private PDPageContentStream cs;
        private float y;

        Folha(PDDocument doc, PDImageXObject logo, PropostaDTO p) {
            this.doc = doc;
            this.logo = logo;
            this.p = p;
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

        void cabecalho(boolean primeira) throws IOException {
            novaPagina();
            if (primeira) {
                cs.drawImage(logo, MARGEM, ALTURA - MARGEM - 46, 46, 46);
                texto(cs, negrito, 20, INDIGO, MARGEM + 58, ALTURA - MARGEM - 20, "Arte Vidros");
                texto(cs, normal, 9, CIANO, MARGEM + 58, ALTURA - MARGEM - 36, SLOGAN);
                direita(cs, negrito, 16, INDIGO, COL_VALOR, ALTURA - MARGEM - 18, "Proposta " + p.numeroFormatado());
                direita(cs, normal, 9, CINZA, COL_VALOR, ALTURA - MARGEM - 33, "Emitida em " + FormatoProposta.data(p.emitidaEm()));
                direita(cs, normal, 9, CINZA, COL_VALOR, ALTURA - MARGEM - 45, p.validade().texto());
                y = ALTURA - MARGEM - 70;
                cs.setStrokingColor(INDIGO);
                cs.setLineWidth(2f);
                cs.moveTo(MARGEM, y);
                cs.lineTo(LARGURA - MARGEM, y);
                cs.stroke();
                y -= 24;
                if (p.status() == StatusOrcamento.RASCUNHO) {
                    texto(cs, negrito, 10, new Color(0xB0, 0x3A, 0x00), MARGEM, y, AVISO_RASCUNHO);
                    y -= 22;
                }
            } else {
                texto(cs, negrito, 11, INDIGO, MARGEM, ALTURA - MARGEM - 8, "Proposta " + p.numeroFormatado() + " (continuação)");
                y = ALTURA - MARGEM - 34;
            }
        }

        private void garantir(float necessario) throws IOException {
            if (y - necessario < RODAPE) {
                cabecalho(false);
                cabecalhoTabela();
            }
        }

        void dadosDoCliente() throws IOException {
            texto(cs, negrito, 9, CIANO, MARGEM, y, "CLIENTE");
            y -= 14;
            for (String linha : quebrar(negrito, 12, p.cliente().nome(), LARGURA - 2 * MARGEM)) {
                texto(cs, negrito, 12, INDIGO, MARGEM, y, linha);
                y -= 15;
            }
            if (p.descricao() != null && !p.descricao().isBlank()) {
                y -= 6;
                texto(cs, negrito, 9, CIANO, MARGEM, y, "DESCRIÇÃO");
                y -= 14;
                for (String linha : quebrar(normal, 11, p.descricao(), LARGURA - 2 * MARGEM)) {
                    garantir(14);
                    texto(cs, normal, 11, Color.BLACK, MARGEM, y, linha);
                    y -= 14;
                }
            }
            y -= 16;
        }

        private void cabecalhoTabela() throws IOException {
            cs.setNonStrokingColor(INDIGO);
            cs.addRect(MARGEM, y - 6, LARGURA - 2 * MARGEM, 20);
            cs.fill();
            texto(cs, negrito, 9, Color.WHITE, MARGEM + 6, y, "ITEM");
            direita(cs, negrito, 9, Color.WHITE, COL_VALOR - 6, y, "VALOR");
            y -= 24;
        }

        void tabela() throws IOException {
            cabecalhoTabela();
            for (PropostaDTO.Item item : p.itens()) {
                List<String> descricao = quebrar(negrito, 10, item.posicao() + ". " + item.descricao(), LARGURA_DESCRICAO);
                List<String> detalhe = quebrar(normal, 9, item.detalhe() == null ? "" : item.detalhe(), LARGURA_DESCRICAO);
                float altura = descricao.size() * 13f + detalhe.size() * 11f + 10f;
                garantir(altura);
                float topo = y;
                for (String l : descricao) {
                    texto(cs, negrito, 10, Color.BLACK, MARGEM + 6, y, l);
                    y -= 13;
                }
                for (String l : detalhe) {
                    texto(cs, normal, 9, CINZA, MARGEM + 6, y, l);
                    y -= 11;
                }
                direita(cs, normal, 10, Color.BLACK, COL_VALOR - 6, topo, FormatoProposta.moeda(item.valor()));
                y -= 4;
                cs.setStrokingColor(LINHA);
                cs.setLineWidth(0.5f);
                cs.moveTo(MARGEM, y);
                cs.lineTo(LARGURA - MARGEM, y);
                cs.stroke();
                y -= 12;
            }
        }

        /** Bloco "Veja em 3D" (HU-28): o QR Code do link do projeto em 3D e uma linha de instrução. */
        void qrCode3d(byte[] png) throws IOException {
            garantir(ALTURA_QR);
            y -= 26;
            PDImageXObject imagem = PDImageXObject.createFromByteArray(doc, png, "qr3d");
            cs.drawImage(imagem, MARGEM, y - LADO_QR + 12, LADO_QR, LADO_QR);
            texto(cs, negrito, 12, INDIGO, MARGEM + LADO_QR + 14, y - 10, "Veja em 3D");
            texto(cs, normal, 9, CINZA, MARGEM + LADO_QR + 14, y - 26, "Aponte a câmera do celular para o QR Code");
            texto(cs, normal, 9, CINZA, MARGEM + LADO_QR + 14, y - 38, "e veja o projeto em 3D.");
            y -= LADO_QR;
        }

        /** Bloco de assinatura (HU-14): imagem, momento, nome do cliente e código de verificação. */
        void assinatura(byte[] png) throws IOException {
            garantir(ALTURA_ASSINATURA);
            y -= 26;
            texto(cs, negrito, 9, CIANO, MARGEM, y, "ASSINATURA");
            PDImageXObject imagem = PDImageXObject.createFromByteArray(doc, png, "assinatura");
            float largura = 220f;
            float altura = Math.min(80f, largura * imagem.getHeight() / imagem.getWidth());
            largura = altura * imagem.getWidth() / imagem.getHeight();
            y -= 8 + altura;
            cs.drawImage(imagem, MARGEM, y, largura, altura);
            y -= 6;
            cs.setStrokingColor(LINHA);
            cs.setLineWidth(0.5f);
            cs.moveTo(MARGEM, y);
            cs.lineTo(MARGEM + 260, y);
            cs.stroke();
            y -= 14;
            PropostaDTO.Assinatura a = p.assinatura();
            texto(cs, negrito, 10, INDIGO, MARGEM, y, "Assinado eletronicamente em " + a.assinadoEmTexto());
            y -= 14;
            texto(cs, normal, 10, Color.BLACK, MARGEM, y, a.assinadoPor());
            y -= 13;
            texto(cs, normal, 9, CINZA, MARGEM, y, "Código de verificação: " + a.codigoVerificacao());
        }

        void totais() throws IOException {
            garantir(ALTURA_TOTAIS);
            y -= 4;
            float rotulo = COL_VALOR - 200;
            texto(cs, normal, 10, CINZA, rotulo, y, "Valor dos itens");
            direita(cs, normal, 10, Color.BLACK, COL_VALOR - 6, y, FormatoProposta.moeda(p.valorItens()));
            y -= 16;
            texto(cs, normal, 10, CINZA, rotulo, y,
                    "Instalação (" + FormatoProposta.percentual(new BigDecimal(p.instalacao().percentual())) + "%)");
            direita(cs, normal, 10, Color.BLACK, COL_VALOR - 6, y, FormatoProposta.moeda(p.instalacao().valor()));
            if (new BigDecimal(p.desconto()).signum() > 0) {
                y -= 16;
                texto(cs, normal, 10, CINZA, rotulo, y, "Desconto");
                direita(cs, normal, 10, Color.BLACK, COL_VALOR - 6, y, "- " + FormatoProposta.moeda(p.desconto()));
            }
            y -= 14;
            cs.setNonStrokingColor(CIANO);
            cs.addRect(rotulo - 6, y - 8, COL_VALOR - rotulo + 6, 26);
            cs.fill();
            texto(cs, negrito, 12, INDIGO, rotulo, y, "Total");
            direita(cs, negrito, 12, INDIGO, COL_VALOR - 6, y, FormatoProposta.moeda(p.valorTotal()));
            y -= 30;
            if (p.formaPagamento() != null) {
                texto(cs, normal, 10, Color.BLACK, MARGEM, y, "Forma de pagamento: " + p.formaPagamento());
                y -= 16;
            }
            texto(cs, normal, 9, CINZA, MARGEM, y, p.validade().texto().substring(0, 1).toUpperCase()
                    + p.validade().texto().substring(1) + ".");
        }
    }
}
