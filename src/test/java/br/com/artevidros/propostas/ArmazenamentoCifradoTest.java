package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.ArmazenamentoArquivos;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** HU-32 (FR-004): arquivos cifrados em repouso, formato antigo legível, gravação atômica e hash do conteúdo original. */
class ArmazenamentoCifradoTest {
    static final String CHAVE = "chave-de-teste-com-mais-de-trinta-e-dois-caracteres";
    static final String OUTRA = "outra-chave-de-teste-com-mais-de-trinta-e-dois-car";
    private static final byte[] PDF = "%PDF-1.7 SENTINELA-ARQUIVO-Maria-Exemplo".getBytes(StandardCharsets.ISO_8859_1);

    @TempDir
    Path pasta;

    private ArmazenamentoArquivos armazenamento(String chave, String anterior) {
        return new ArmazenamentoArquivos(pasta.toString(), new CifradorCampo(chave, anterior));
    }

    @Test
    void gravaCifradoELeDeVolta() throws Exception {
        ArmazenamentoArquivos a = armazenamento(CHAVE, "");
        a.gravar("propostas/1.pdf", PDF);
        byte[] emDisco = Files.readAllBytes(pasta.resolve("propostas/1.pdf"));
        assertThat(new String(emDisco, StandardCharsets.ISO_8859_1)).startsWith("AVC1").doesNotContain("SENTINELA")
                .doesNotContain("%PDF");
        assertThat(a.ler("propostas/1.pdf")).contains(PDF);
    }

    @Test
    void hashContinuaSendoDoConteudoOriginal() {
        assertThat(ArmazenamentoArquivos.sha256(PDF)).hasSize(64);
    }

    @Test
    void formatoAntigoEmClaroContinuaLegivel() throws Exception {
        Files.createDirectories(pasta.resolve("propostas"));
        Files.write(pasta.resolve("propostas/antigo.pdf"), PDF);
        assertThat(armazenamento(CHAVE, "").ler("propostas/antigo.pdf")).contains(PDF);
    }

    @Test
    void gravacaoAtomicaNaoDeixaTemporarios() throws Exception {
        armazenamento(CHAVE, "").gravar("a/b.pdf", PDF);
        try (Stream<Path> arquivos = Files.walk(pasta)) {
            assertThat(arquivos.filter(Files::isRegularFile).map(p -> p.getFileName().toString()))
                    .containsExactly("b.pdf");
        }
    }

    @Test
    void migrarCifraOsAntigosERegravaOsDeChaveAnterior() throws Exception {
        Files.createDirectories(pasta.resolve("p"));
        Files.write(pasta.resolve("p/claro.pdf"), PDF);
        armazenamento(CHAVE, "").gravar("p/velho.pdf", PDF);

        ArmazenamentoArquivos novo = armazenamento(OUTRA, CHAVE);
        ArmazenamentoArquivos.Situacao antes = novo.situacao();
        assertThat(antes.total()).isEqualTo(2);
        assertThat(antes.emClaro()).isEqualTo(1);
        assertThat(antes.comOutraChave()).isEqualTo(1);

        assertThat(novo.migrar()).isEqualTo(2);
        assertThat(novo.situacao().emClaro()).isZero();
        assertThat(novo.situacao().comOutraChave()).isZero();
        assertThat(novo.migrar()).isZero();
        assertThat(novo.ler("p/claro.pdf")).contains(PDF);
        assertThat(armazenamento(OUTRA, "").ler("p/velho.pdf")).contains(PDF);
    }

    @Test
    void arquivoAdulteradoFalhaSemVazarConteudo() throws Exception {
        ArmazenamentoArquivos a = armazenamento(CHAVE, "");
        a.gravar("x.pdf", PDF);
        byte[] emDisco = Files.readAllBytes(pasta.resolve("x.pdf"));
        emDisco[emDisco.length - 1] ^= 1;
        Files.write(pasta.resolve("x.pdf"), emDisco);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> a.ler("x.pdf"))
                .isInstanceOf(IllegalStateException.class).hasMessageNotContaining("SENTINELA");
    }
}
