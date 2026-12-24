package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * HU-32 (T010, FR-001, FR-002, SC-001): o que a aplicação grava pelas rotas fica cifrado nas colunas {@code *_cif}, com o
 * índice cego correspondente, e o valor decifrado é igual ao enviado. Nas colunas cifradas e nos índices nunca há o valor
 * em claro (a ausência de claro no banco inteiro é provada em {@code ContracaoLgpdTest}).
 */
class InventarioCifradoTest extends ClienteTesteBase {
    @Autowired
    CifradorCampo cifrador;

    @Test
    void clienteGravadoPelaApiFicaCifradoComIndices() throws Exception {
        long id = corpo(chamarJson(post("/api/clientes"), corpo("Cliente Inventario", "31955554444",
                "inventario@exemplo.com.br", "Rua do Inventario, 5", "Belo Horizonte"))).get("dados").get("id").asLong();
        Map<String, Object> c = jdbc.queryForMap("SELECT * FROM clientes WHERE id = ?", id);
        assertThat(cifrador.decifrar((String) c.get("nome_cif"))).isEqualTo("Cliente Inventario");
        assertThat(cifrador.decifrar((String) c.get("telefone_cif"))).isEqualTo("31955554444");
        assertThat(cifrador.decifrar((String) c.get("email_cif"))).isEqualTo("inventario@exemplo.com.br");
        assertThat(cifrador.decifrar((String) c.get("endereco_cif"))).isEqualTo("Rua do Inventario, 5");
        assertThat(c.get("telefone_idx")).isEqualTo(cifrador.indice("cliente.telefone", "31955554444"));
        assertThat(c.get("email_idx")).isEqualTo(cifrador.indice("cliente.email", "inventario@exemplo.com.br"));
        assertThat((String) c.get("nome_cif")).startsWith("k");

        chamarJson(put("/api/clientes/" + id), "{\"nome\":\"Cliente Inventario\",\"documento\":\"52998224725\"}");
        assertThat(jdbc.queryForObject("SELECT documento_idx FROM clientes WHERE id = ?", String.class, id))
                .isEqualTo(cifrador.indice("cliente.documento", "52998224725"));
    }

    @Test
    void nenhumaColunaCifradaNemIndiceTemValorEmClaro() throws Exception {
        chamarJson(post("/api/clientes"), corpo("Cliente Inventario", "31955554444", "inventario@exemplo.com.br",
                "Rua do Inventario, 5", "Belo Horizonte"));
        chamarJson(post("/api/fornecedores"), "{\"nome\":\"Forn Inventario\",\"telefone\":\"3133334444\","
                + "\"categorias\":[\"VIDRO\"],\"prazoMedioDias\":3}");
        List<String> colunas = jdbc.queryForList("SELECT table_name || '.' || column_name FROM information_schema.columns"
                + " WHERE table_schema = 'public' AND (column_name LIKE '%\\_cif' ESCAPE '\\' OR column_name LIKE '%\\_idx'"
                + " ESCAPE '\\')", String.class);
        assertThat(colunas).contains("clientes.nome_cif", "usuarios.email_cif", "fornecedores.telefone_cif",
                "contratos.texto_cif", "clientes.telefone_idx");
        for (String tc : colunas) {
            String[] p = tc.split("\\.");
            for (String valor : jdbc.queryForList("SELECT " + p[1] + "::text FROM " + p[0] + " WHERE " + p[1] + " IS NOT NULL",
                    String.class)) {
                if (p[1].endsWith("_cif")) {
                    assertThat(valor).as(tc).matches("k[0-9a-f]{8}:.+");
                }
                assertThat(valor).as(tc).doesNotContain("Inventario", "31955554444", "3133334444", "inventario@");
            }
        }
    }
}
