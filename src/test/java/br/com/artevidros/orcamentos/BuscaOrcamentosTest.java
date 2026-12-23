package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-15 (T003): busca por cliente (sem maiúsculas e acentos) e por número. FR-003, SC-006, CA-3. */
class BuscaOrcamentosTest extends AcompanhamentoTesteBase {

    private List<Long> ids(String busca) throws Exception {
        JsonNode itens = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/orcamentos")
                .param("busca", busca))).get("dados").get("itens");
        List<Long> ids = new ArrayList<>();
        itens.forEach(i -> ids.add(i.get("id").asLong()));
        return ids;
    }

    @Test
    void buscaPorClienteSemDiferenciarMaiusculasENemAcentos() throws Exception {
        long maria = rascunhoDe("Maria Fernandes", "Box");
        long jose = rascunhoDe("José Silva", "Janela");
        assertThat(ids("maria")).containsExactly(maria);
        assertThat(ids("MARIA")).containsExactly(maria);
        assertThat(ids("María")).containsExactly(maria);
        assertThat(ids("fernand")).containsExactly(maria);
        assertThat(ids("jose")).containsExactly(jose);
        assertThat(ids("José")).containsExactly(jose);
        assertThat(ids("  maria  ")).containsExactly(maria);
        assertThat(ids("zzz")).isEmpty();
        assertThat(listar("busca=zzz").get("total").asLong()).isZero();
    }

    @Test
    void buscaPorNumeroEmVariosFormatos() throws Exception {
        long alvo = rascunhoDe("Ana Souza", "Janela");
        long outro = rascunhoDe("Bruno Lima", "Porta");
        jdbc.update("UPDATE orcamentos SET numero = 148 WHERE id = ?", alvo);
        jdbc.update("UPDATE orcamentos SET numero = 200 WHERE id = ?", outro);
        assertThat(ids("148")).containsExactly(alvo);
        assertThat(ids("0148")).containsExactly(alvo);
        assertThat(ids("#0148")).containsExactly(alvo);
        assertThat(ids("# 148")).containsExactly(alvo);
        assertThat(ids("#200")).containsExactly(outro);
        assertThat(ids("999")).isEmpty();
    }

    @Test
    void numeroMuitoGrandeNaoQuebra() throws Exception {
        rascunhoDe("Ana Souza", "Janela");
        assertThat(ids("99999999999999999999")).isEmpty();
    }

    @Test
    void coringasDoLikeSaoEscapados() throws Exception {
        long a = rascunhoDe("Joao_Souza", "Janela");
        rascunhoDe("Joaoxsouza", "Porta");
        rascunhoDe("100% Vidros", "Box");
        assertThat(ids("joao_souza")).containsExactly(a);
        assertThat(ids("_")).containsExactly(a);
        assertThat(ids("%")).hasSize(1);
        assertThat(ids("\\")).isEmpty();
    }

    @Test
    void tentativaDeInjecaoNaoVazaNemApagaDados() throws Exception {
        rascunhoDe("Ana Souza", "Janela");
        assertThat(ids("x' OR '1'='1")).isEmpty();
        assertThat(ids("'; DROP TABLE orcamentos; --")).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamentos", Integer.class)).isEqualTo(1);
    }

    @Test
    void buscaSomaComOFiltroDeStatus() throws Exception {
        rascunhoDe("Maria Fernandes", "Box");
        long enviado = enviadoDe("Maria Santos", "Janela");
        JsonNode itens = listar("status=ENVIADO&busca=maria").get("itens");
        assertThat(itens.size()).isEqualTo(1);
        assertThat(itens.get(0).get("id").asLong()).isEqualTo(enviado);
    }
}
