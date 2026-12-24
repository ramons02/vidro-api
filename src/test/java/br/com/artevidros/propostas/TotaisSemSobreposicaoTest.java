package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.PropostaPdfGerador;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.junit.jupiter.api.Test;

/** O bloco de totais não se sobrepõe: a faixa "Total" fica abaixo da última linha (Instalação ou Desconto). */
class TotaisSemSobreposicaoTest {
    private final PropostaPdfGerador gerador = new PropostaPdfGerador();

    /** Ordenada (de cima para baixo) da primeira linha que começa com cada rótulo do bloco, na última ocorrência. */
    private static Map<String, Float> linhas(byte[] pdf) throws IOException {
        Map<String, Float> y = new LinkedHashMap<>();
        try (PDDocument d = Loader.loadPDF(pdf)) {
            PDFTextStripper s = new PDFTextStripper() {
                @Override
                protected void writeString(String texto, List<TextPosition> pos) throws IOException {
                    for (String r : new String[] {"Valor dos itens", "Instalação", "Desconto", "Total"}) {
                        if (texto.startsWith(r) && !pos.isEmpty()) {
                            y.put(r, pos.get(0).getYDirAdj() + 10000f * (getCurrentPageNo() - 1));
                        }
                    }
                    super.writeString(texto, pos);
                }
            };
            s.setSortByPosition(true);
            s.getText(d);
        }
        return y;
    }

    private static void confere(byte[] pdf) throws IOException {
        Map<String, Float> y = linhas(pdf);
        assertThat(y).containsKeys("Valor dos itens", "Instalação", "Total");
        assertThat(y.get("Instalação") - y.get("Valor dos itens")).isGreaterThanOrEqualTo(14f);
        float ultima = y.containsKey("Desconto") ? y.get("Desconto") : y.get("Instalação");
        // a faixa começa 18 pt acima da linha Total; a linha anterior precisa ficar acima dela com folga
        assertThat(y.get("Total") - ultima).isGreaterThanOrEqualTo(26f);
    }

    @Test
    void todasAsVariantesMantemOsTotaisSeparados() throws Exception {
        for (StatusOrcamento s : StatusOrcamento.values()) {
            confere(gerador.gerar(ExemplosProposta.exemplo(s)));
        }
        confere(gerador.gerar(ExemplosProposta.comItens(30)));
        confere(gerador.gerar(ExemplosProposta.comItens(3)));
        BufferedImage img = new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream qr = new ByteArrayOutputStream();
        ImageIO.write(img, "png", qr);
        confere(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO), qr.toByteArray()));
    }
}
