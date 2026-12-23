package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** HU-19 (T017): nenhum double ou float no módulo financeiro. FR-013 e SC-005. */
class SemPontoFlutuanteTest {
    private static final Path PASTA = Path.of("src/main/java/br/com/artevidros/business/financeiro");
    private static final Pattern PROIBIDO = Pattern.compile("\\b(double|float|Double|Float)\\b");

    @Test
    void classesDoFinanceiroNaoUsamPontoFlutuante() throws IOException {
        List<Path> fontes;
        try (Stream<Path> arquivos = Files.walk(PASTA)) {
            fontes = arquivos.filter(p -> p.toString().endsWith(".java")).toList();
        }
        assertThat(fontes).isNotEmpty();
        for (Path fonte : fontes) {
            assertThat(PROIBIDO.matcher(Files.readString(fonte)).find()).as(fonte.getFileName().toString()).isFalse();
        }
    }
}
