package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.assinatura.ImagensTeste;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** HU-18 (T011): a imagem da assinatura e os dados do cliente não vão para o log. FR-010 e SC-005. */
@ExtendWith(OutputCaptureExtension.class)
class SemSegredoEmLogTest extends GuiaObraTesteBase {

    @Test
    void imagemENomeDoClienteNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        jdbc.update("UPDATE clientes SET nome = 'Zuleica Quaresma', telefone = '31977776666', nome_cif = NULL, telefone_cif = NULL WHERE id = ?", clienteId);
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        byte[] png = ImagensTeste.traco();
        entregarBruto(id, png);
        entregarBruto(id, png);
        entregarBruto(id, ImagensTeste.pesada());
        assinaturaBruta(id);
        guiaBruta(987654L);
        String log = saida.getAll();
        String b64 = Base64.getEncoder().encodeToString(png);
        assertThat(log).doesNotContain(b64.substring(0, 60), "Zuleica", "Quaresma", "31977776666");
    }
}
