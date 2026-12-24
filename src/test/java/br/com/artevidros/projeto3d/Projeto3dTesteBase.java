package br.com.artevidros.projeto3d;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.propostas.PropostaTesteBase;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.NotFoundException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.web.servlet.MvcResult;

/** Base dos testes do projeto 3D (HU-28): orçamento com vidro e esquadria, rotas e leitura de QR Code. Dados fictícios. */
public abstract class Projeto3dTesteBase extends PropostaTesteBase {
    protected static final String MSG_INVALIDO = "Link inválido ou expirado.";

    @Value("${app.url-publica}")
    protected String urlPublica;

    protected MvcResult estado(long id) throws Exception {
        return chamar(get("/api/projeto-3d/orcamento/" + id));
    }

    protected MvcResult link(long id) throws Exception {
        return chamar(post("/api/projeto-3d/orcamento/" + id + "/link"));
    }

    protected MvcResult qrcode(long id, String tamanho) throws Exception {
        return chamar(tamanho == null ? get("/api/projeto-3d/orcamento/" + id + "/qrcode")
                : get("/api/projeto-3d/orcamento/" + id + "/qrcode").param("tamanho", tamanho));
    }

    protected MvcResult desativar(long id) throws Exception {
        return chamar(post("/api/projeto-3d/orcamento/" + id + "/desativar"));
    }

    protected MvcResult renovar(long id) throws Exception {
        return chamar(post("/api/projeto-3d/orcamento/" + id + "/renovar"));
    }

    protected MvcResult publico(String token) throws Exception {
        return mvc.perform(get("/api/publico/projeto-3d/" + token)).andReturn();
    }

    /** Token do link vigente, lido do banco. */
    protected String tokenVigente(long orcamentoId) {
        return jdbc.queryForObject("SELECT token FROM projeto_3d_links WHERE orcamento_id = ? AND ativo", String.class, orcamentoId);
    }

    protected String urlEsperada(String token) {
        return (urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica) + "/3d/" + token;
    }

    /** Decodifica um QR Code PNG; vazio se não houver QR Code legível na imagem. */
    protected static String decodificar(BufferedImage imagem) {
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagem)))).getText();
        } catch (NotFoundException | com.google.zxing.ChecksumException | com.google.zxing.FormatException e) {
            return null;
        }
    }

    protected static String decodificarPng(byte[] png) throws IOException {
        return decodificar(ImageIO.read(new ByteArrayInputStream(png)));
    }

    /** Textos dos QR Codes legíveis entre as imagens do PDF. */
    protected static List<String> qrCodesDoPdf(byte[] pdf) throws IOException {
        List<String> achados = new ArrayList<>();
        try (PDDocument d = Loader.loadPDF(pdf)) {
            for (PDPage pagina : d.getPages()) {
                for (COSName nome : pagina.getResources().getXObjectNames()) {
                    PDXObject x = pagina.getResources().getXObject(nome);
                    if (x instanceof PDImageXObject img) {
                        String texto = decodificar(img.getImage());
                        if (texto != null) {
                            achados.add(texto);
                        }
                    }
                }
            }
        }
        return achados;
    }
}
