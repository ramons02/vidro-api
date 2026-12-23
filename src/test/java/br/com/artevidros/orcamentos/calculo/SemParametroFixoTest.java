package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** HU-12 (T007): trespasse, desconto e preço não podem estar fixos no código de produção. FR-008, SC-005. */
class SemParametroFixoTest {
    private static final Path CALCULO = Path.of("src/main/java/br/com/artevidros/business/orcamentos/calculo");
    private static final Path ESQUADRIA = Path.of("src/main/java/br/com/artevidros/business/orcamentos/esquadria");
    private static final Pattern DECIMAL_FIXO = Pattern.compile("\\b[0-9]+\\.[0-9]+\\b");
    private static final Pattern BIGDECIMAL_FIXO = Pattern.compile("new BigDecimal\\(\"([^\"]*)\"\\)");
    /** Constantes de unidade: centímetros por metro e por m². */
    private static final Set<String> PERMITIDOS = Set.of("100", "10000");

    private static List<Path> fontes() throws IOException {
        List<Path> todos = new ArrayList<>();
        for (Path pasta : List.of(CALCULO, ESQUADRIA)) {
            if (Files.exists(pasta)) {
                try (Stream<Path> s = Files.list(pasta)) {
                    s.filter(p -> p.toString().endsWith(".java")).forEach(todos::add);
                }
            }
        }
        return todos;
    }

    private static String semComentarios(String fonte) {
        return fonte.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    @Test
    void nenhumNumeroDecimalFixoNoCodigoDeCalculo() throws IOException {
        List<Path> fontes = fontes();
        assertThat(fontes).isNotEmpty();
        for (Path p : fontes) {
            String codigo = semComentarios(Files.readString(p)).replaceAll("\"[^\"]*\"", "\"\"");
            assertThat(DECIMAL_FIXO.matcher(codigo).find()).as(p.getFileName() + " sem decimal fixo").isFalse();
        }
    }

    @Test
    void soConstantesDeUnidadeEmBigDecimal() throws IOException {
        for (Path p : fontes()) {
            Matcher m = BIGDECIMAL_FIXO.matcher(semComentarios(Files.readString(p)));
            while (m.find()) {
                assertThat(PERMITIDOS).as(p.getFileName() + " usa BigDecimal(\"" + m.group(1) + "\")").contains(m.group(1));
            }
        }
    }

    @Test
    void semPontoFlutuanteNaEsquadria() throws IOException {
        Pattern proibido = Pattern.compile("\\b(double|float|Double|Float)\\b|\\bMath\\.");
        for (Path p : fontes()) {
            assertThat(proibido.matcher(semComentarios(Files.readString(p))).find()).as(p.getFileName().toString()).isFalse();
        }
    }

    @Test
    void detectorPegaOsValoresFixos() {
        assertThat(DECIMAL_FIXO.matcher("x = 3.5;").find()).isTrue();
        assertThat(BIGDECIMAL_FIXO.matcher("new BigDecimal(\"38\")").find()).isTrue();
    }
}
