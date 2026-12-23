package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-05 (T008): reenvio da fila pelo mesmo idLocal não duplica. FR-012, SC-005. */
class CadastroIdempotenteTest extends ClienteTesteBase {

    @Test
    void mesmoIdLocalResultaEmUmUnicoCliente() throws Exception {
        String idLocal = UUID.randomUUID().toString();
        String corpoJson = "{\"nome\":\"Offline Exemplo\",\"telefone\":\"31988221010\",\"idLocal\":\"" + idLocal + "\"}";
        MvcResult primeiro = chamarJson(post("/api/clientes"), corpoJson);
        assertThat(status(primeiro)).isEqualTo(201);
        MvcResult segundo = chamarJson(post("/api/clientes"), corpoJson);
        assertThat(status(segundo)).isEqualTo(200);
        assertThat(corpo(segundo).get("mensagem").asString()).isEqualTo("Cliente já cadastrado.");
        assertThat(corpo(segundo).get("dados").get("id").asLong()).isEqualTo(corpo(primeiro).get("dados").get("id").asLong());
        assertThat(corpo(segundo).get("dados").get("idLocal").asString()).isEqualTo(idLocal);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isEqualTo(1);
    }

    @Test
    void idLocaisDiferentesCriamClientesDiferentes() throws Exception {
        for (int i = 0; i < 2; i++) {
            chamarJson(post("/api/clientes"), "{\"nome\":\"A\",\"idLocal\":\"" + UUID.randomUUID() + "\"}");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isEqualTo(2);
    }
}
