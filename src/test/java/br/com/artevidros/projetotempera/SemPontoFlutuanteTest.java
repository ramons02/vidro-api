package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * HU-16 (T010): nenhum double ou float no módulo do projeto para têmpera. SC-005. O desenho do PDF fica de fora:
 * as coordenadas da página usam o ponto flutuante da própria biblioteca e não são medidas nem valores.
 */
class SemPontoFlutuanteTest {

    private static final Path PASTA = Path.of("src/main/java/br/com/artevidros/business/projetotempera");
    private static final Pattern PROIBIDO = Pattern.compile("\\b(double|float|Double|Float)\\b|\\bMath\\.");

    @Test
    void moduloNaoUsaPontoFlutuante() throws IOException {
        try (Stream<Path> arquivos = Files.list(PASTA)) {
            List<Path> java = arquivos.filter(p -> p.toString().endsWith(".java") && !p.toString().endsWith("Pdf.java")).toList();
            assertThat(java).isNotEmpty();
            for (Path p : java) {
                String fonte = Files.readString(p).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
                assertThat(PROIBIDO.matcher(fonte).find()).as(p.getFileName() + " sem double/float").isFalse();
            }
        }
    }

    @Test
    void calculoPuroNaoUsaSpring() throws IOException {
        String fonte = Files.readString(PASTA.resolve("CalculoVidroService.java"));
        assertThat(fonte).doesNotContain("org.springframework").doesNotContain("JdbcTemplate");
    }
}
