package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** HU-10 (T010): varredura do código de cálculo, sem ponto flutuante. FR-004 e constituição, Princípio IV. */
class SemPontoFlutuanteTest {

    private static final Path PASTA = Path.of("src/main/java/br/com/artevidros/business/orcamentos/calculo");
    private static final Pattern PROIBIDO = Pattern.compile("\\b(double|float|Double|Float)\\b|\\bMath\\.");

    @Test
    void pastaDeCalculoExisteEOcupaClassesPuras() throws IOException {
        try (Stream<Path> arquivos = Files.list(PASTA)) {
            List<Path> java = arquivos.filter(p -> p.toString().endsWith(".java")).toList();
            assertThat(java).isNotEmpty();
            for (Path p : java) {
                String fonte = Files.readString(p);
                assertThat(PROIBIDO.matcher(semComentarios(fonte)).find()).as(p.getFileName() + " sem double/float")
                        .isFalse();
                assertThat(fonte).as(p.getFileName() + " sem Spring").doesNotContain("org.springframework");
            }
        }
    }

    @Test
    void detectorPegaOsTiposProibidos() {
        assertThat(PROIBIDO.matcher("double x = 1;").find()).isTrue();
        assertThat(PROIBIDO.matcher("Float y;").find()).isTrue();
        assertThat(PROIBIDO.matcher("BigDecimal z;").find()).isFalse();
    }

    private static String semComentarios(String fonte) {
        return fonte.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }
}
