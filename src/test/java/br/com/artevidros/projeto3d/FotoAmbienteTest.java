package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T010): foto do local, tipo real, tamanho, metadados, exclusão e orçamento recusado. FR-008, FR-009, SC-005. */
class FotoAmbienteTest extends Projeto3dTesteBase {
    private static final String MSG_FOTO = "Envie uma foto JPG ou PNG de até 2 MB.";

    @Test
    void salvaPngEDevolveAsDimensoes() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Foto salva.");
        assertThat(corpo(r).get("dados").get("larguraPx").asInt()).isEqualTo(400);
        assertThat(corpo(r).get("dados").get("alturaPx").asInt()).isEqualTo(300);
        var estado = corpo(estado(id)).get("dados");
        assertThat(estado.get("foto").get("larguraPx").asInt()).isEqualTo(400);
        assertThat(estado.get("posicao").isNull()).isTrue();
    }

    @Test
    void aceitaJpegPeloConteudoMesmoComTipoDeclaradoErrado() throws Exception {
        long id = orcamentoMisto();
        assertThat(status(enviarFoto(id, imagem("jpg", 320, 200), "x.png", "application/octet-stream"))).isEqualTo(200);
        MvcResult f = fotoAdmin(id);
        assertThat(status(f)).isEqualTo(200);
        assertThat(f.getResponse().getContentType()).isEqualTo("image/jpeg");
        assertThat(f.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(ImageIO.read(new ByteArrayInputStream(f.getResponse().getContentAsByteArray())).getWidth()).isEqualTo(320);
    }

    @Test
    void recusaConteudoQueNaoEJpgNemPng() throws Exception {
        long id = orcamentoMisto();
        byte[] texto = "isto nao e uma imagem".getBytes(StandardCharsets.UTF_8);
        byte[] gif = new byte[] {'G', 'I', 'F', '8', '9', 'a', 1, 0, 1, 0, 0, 0, 0, ';'};
        for (byte[] ruim : new byte[][] {texto, gif, new byte[0]}) {
            MvcResult r = enviarFoto(id, ruim, "foto.jpg", "image/jpeg");
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_FOTO);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_ambientes", Integer.class)).isZero();
    }

    @Test
    void recusaMaisDe2MbEMaisDe1600Px() throws Exception {
        long id = orcamentoMisto();
        MvcResult grande = enviarFoto(id, new byte[2 * 1024 * 1024 + 1], "foto.jpg", "image/jpeg");
        assertThat(status(grande)).isEqualTo(400);
        assertThat(corpo(grande).get("mensagem").asString()).isEqualTo(MSG_FOTO);
        MvcResult larga = enviarFoto(id, imagem("png", 1601, 100), "foto.png", "image/png");
        assertThat(status(larga)).isEqualTo(400);
        assertThat(status(enviarFoto(id, imagem("png", 1600, 100), "foto.png", "image/png"))).isEqualTo(200);
    }

    @Test
    void removeMetadadosDoJpeg() throws Exception {
        long id = orcamentoMisto();
        byte[] original = imagem("jpg", 200, 100);
        byte[] exif = ("Exif\0\0GPS-LOCAL-SECRETO").getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream com = new ByteArrayOutputStream();
        com.write(original, 0, 2);
        com.write(0xFF);
        com.write(0xE1);
        com.write((exif.length + 2) >> 8);
        com.write((exif.length + 2) & 0xFF);
        com.write(exif);
        com.write(original, 2, original.length - 2);
        assertThat(new String(com.toByteArray(), StandardCharsets.ISO_8859_1)).contains("GPS-LOCAL-SECRETO");
        assertThat(status(enviarFoto(id, com.toByteArray(), "gps.jpg", "image/jpeg"))).isEqualTo(200);
        byte[] guardada = fotoAdmin(id).getResponse().getContentAsByteArray();
        String texto = new String(guardada, StandardCharsets.ISO_8859_1);
        assertThat(texto).doesNotContain("GPS-LOCAL-SECRETO").doesNotContain("Exif");
    }

    @Test
    void removeMetadadosDoPng() throws Exception {
        long id = orcamentoMisto();
        byte[] original = imagem("png", 200, 100);
        byte[] dados = "Comment\0LOCALIZACAO-SECRETA".getBytes(StandardCharsets.ISO_8859_1);
        byte[] tipo = "tEXt".getBytes(StandardCharsets.ISO_8859_1);
        CRC32 crc = new CRC32();
        crc.update(tipo);
        crc.update(dados);
        ByteArrayOutputStream chunk = new ByteArrayOutputStream();
        chunk.write(java.nio.ByteBuffer.allocate(4).putInt(dados.length).array());
        chunk.write(tipo);
        chunk.write(dados);
        chunk.write(java.nio.ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
        int fim = original.length - 12;
        ByteArrayOutputStream com = new ByteArrayOutputStream();
        com.write(original, 0, fim);
        com.write(chunk.toByteArray());
        com.write(original, fim, 12);
        assertThat(new String(com.toByteArray(), StandardCharsets.ISO_8859_1)).contains("LOCALIZACAO-SECRETA");
        assertThat(status(enviarFoto(id, com.toByteArray(), "gps.png", "image/png"))).isEqualTo(200);
        String texto = new String(fotoAdmin(id).getResponse().getContentAsByteArray(), StandardCharsets.ISO_8859_1);
        assertThat(texto).doesNotContain("LOCALIZACAO-SECRETA").doesNotContain("tEXt");
    }

    @Test
    void trocarAFotoApagaAPosicaoEOArquivoAntigo() throws Exception {
        long id = orcamentoComAmbiente();
        String antigo = jdbc.queryForObject("SELECT caminho FROM projeto_3d_ambientes WHERE orcamento_id = ?", String.class, id);
        assertThat(java.nio.file.Files.exists(DIRETORIO.resolve(antigo))).isTrue();
        assertThat(status(enviarFoto(id, imagem("png", 500, 500), "nova.png", "image/png"))).isEqualTo(200);
        assertThat(corpo(estado(id)).get("dados").get("posicao").isNull()).isTrue();
        assertThat(java.nio.file.Files.exists(DIRETORIO.resolve(antigo))).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_ambientes WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void excluirApagaLinhaEArquivo() throws Exception {
        long id = orcamentoComAmbiente();
        String caminho = jdbc.queryForObject("SELECT caminho FROM projeto_3d_ambientes WHERE orcamento_id = ?", String.class, id);
        MvcResult r = excluirFoto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Foto excluída.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_ambientes", Integer.class)).isZero();
        assertThat(java.nio.file.Files.exists(DIRETORIO.resolve(caminho))).isFalse();
        assertThat(status(fotoAdmin(id))).isEqualTo(404);
        assertThat(status(excluirFoto(id))).isEqualTo(200);
    }

    @Test
    void orcamentoRecusadoRecebe409NasAlteracoes() throws Exception {
        long id = orcamentoComAmbiente();
        assertThat(status(enviarBruto(id))).isEqualTo(200);
        assertThat(status(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/orcamentos/" + id + "/recusar"))))
                .isEqualTo(200);
        assertThat(status(enviarFoto(id, imagem("png", 100, 100), "a.png", "image/png"))).isEqualTo(409);
        assertThat(status(excluirFoto(id))).isEqualTo(409);
        assertThat(status(salvarPosicao(id, posicao(primeiroItem(id), "0.5", "0.5", "0.2", "0", "0")))).isEqualTo(409);
        assertThat(status(fotoAdmin(id))).isEqualTo(200);
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        assertThat(status(enviarFoto(999999, imagem("png", 100, 100), "a.png", "image/png"))).isEqualTo(404);
        assertThat(status(fotoAdmin(999999))).isEqualTo(404);
        assertThat(status(excluirFoto(999999))).isEqualTo(404);
        assertThat(status(salvarPosicao(999999, posicao(1, "0.5", "0.5", "0.2", "0", "0")))).isEqualTo(404);
    }
}
