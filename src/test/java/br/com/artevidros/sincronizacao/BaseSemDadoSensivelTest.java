package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** HU-22 (T005): a base não leva usuários, hash, token nem financeiro. FR-017, SC-005. */
class BaseSemDadoSensivelTest extends SincronizacaoTesteBase {

    @Test
    void baseNaoTemUsuariosHashTokenNemFinanceiro() throws Exception {
        criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-5), "Com dados");
        String completa = chamar(get("/api/sincronizacao/base")).getResponse().getContentAsString();
        String incremental = chamar(get("/api/sincronizacao/base").param("desde", "2020-01-01T00:00:00-03:00"))
                .getResponse().getContentAsString();
        String hash = jdbc.queryForObject("SELECT senha_hash FROM usuarios WHERE id = ?", String.class, idDoUsuario(DONO));

        for (String corpo : new String[] {completa, incremental}) {
            assertThat(corpo).doesNotContain(DONO, hash, token, "senha", "token", "lancamento", "usuarios");
            assertThat(json.readTree(corpo).get("dados").propertyNames())
                    .containsExactlyInAnyOrder("geradaEm", "completa", "clientes", "materiais", "linhas", "tipologias",
                            "orcamentos", "removidos", "avisos");
        }
    }
}
