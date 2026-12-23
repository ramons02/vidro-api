package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-26 (T015): nem o .xlsx nem o JSON trazem nome, telefone ou endereço do cliente. FR-015 e SC-005. */
class SemDadosPessoaisTest extends ListaComprasTesteBase {
    private static final String[] PROIBIDOS = {"Maria Fernandes", "31988221010", "maria@exemplo.com.br",
            "Rua das Flores", "Belo Horizonte"};

    @Test
    void jsonEPlanilhaNaoTemDadosDoCliente() throws Exception {
        long id = aprovadoPadrao();
        String json = listaBruta(id, "").getResponse().getContentAsString();
        for (String p : PROIBIDOS) {
            assertThat(json).doesNotContain(p);
        }
        MvcResult r = excelBruto(id, "");
        StringBuilder todo = new StringBuilder();
        Path arquivo = Files.createTempFile("lista-compras-teste", ".xlsx");
        try {
            Files.write(arquivo, r.getResponse().getContentAsByteArray());
            try (ZipFile zip = new ZipFile(arquivo.toFile())) {
                for (ZipEntry e : java.util.Collections.list(zip.entries())) {
                    try (var in = zip.getInputStream(e)) {
                        todo.append(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                    }
                }
            }
        } finally {
            Files.deleteIfExists(arquivo);
        }
        assertThat(todo.length()).isPositive();
        for (String p : PROIBIDOS) {
            assertThat(todo.toString()).doesNotContain(p);
        }
    }
}
