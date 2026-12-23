package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-08 (T005): listagem. FR-001, FR-013 e CA-1. */
class TipologiaListagemTest extends TipologiaTesteBase {

    private List<String> nomes() throws Exception {
        MvcResult r = chamar(get("/api/tipologias"));
        assertThat(status(r)).isEqualTo(200);
        List<String> nomes = new ArrayList<>();
        for (JsonNode t : corpo(r).get("dados")) {
            nomes.add(t.get("nome").asString());
        }
        return nomes;
    }

    @Test
    void lista_as_12_da_biblioteca_pelo_id() throws Exception {
        List<String> nomes = nomes();
        assertThat(nomes).hasSize(12);
        assertThat(nomes.get(0)).isEqualTo("Box frontal 2 folhas");
        assertThat(nomes.get(11)).isEqualTo("Maxim-ar");
    }

    @Test
    void proprias_vem_primeiro_com_as_mais_recentes_antes() throws Exception {
        inserirPropriaVidro("Propria antiga");
        inserirPropriaVidro("Propria nova");
        List<String> nomes = nomes();
        assertThat(nomes).hasSize(14);
        assertThat(nomes.subList(0, 3)).containsExactly("Propria nova", "Propria antiga", "Box frontal 2 folhas");
    }

    @Test
    void inativas_nao_aparecem_nem_com_o_parametro_inativos() throws Exception {
        long id = inserirPropriaVidro("Propria inativa");
        jdbc.update("UPDATE tipologias SET ativo = false WHERE id = ?", id);
        jdbc.update("UPDATE tipologias SET ativo = false WHERE nome = 'Tampo de mesa'");
        try {
            assertThat(nomes()).hasSize(11).doesNotContain("Propria inativa", "Tampo de mesa");
            MvcResult r = chamar(get("/api/tipologias").param("inativos", "true"));
            assertThat(corpo(r).get("dados")).hasSize(11);
        } finally {
            jdbc.update("UPDATE tipologias SET ativo = true WHERE nome = 'Tampo de mesa'");
        }
    }

    @Test
    void campos_do_dto_de_biblioteca_de_aluminio() throws Exception {
        JsonNode t = achar("Janela 2 folhas");
        assertThat(t.get("categoria").asString()).isEqualTo("ALUMINIO");
        assertThat(t.get("modelo").asString()).isEqualTo("JANELA");
        assertThat(t.get("folhas").asInt()).isEqualTo(2);
        assertThat(t.get("propria").asBoolean()).isFalse();
        assertThat(t.get("ativo").asBoolean()).isTrue();
        assertThat(t.get("meiaEsquadria").asBoolean()).isTrue();
        assertThat(t.get("linhaAluminioId").isNull()).isTrue();
        assertThat(t.get("linhaAluminioNome").isNull()).isTrue();
        assertThat(t.get("trespasseCm").isNull()).isTrue();
        assertThat(t.get("descontoAlturaCm").isNull()).isTrue();
        assertThat(t.get("dataHoraCriacao").isNull()).isFalse();
    }

    @Test
    void vidro_tem_meia_esquadria_nula() throws Exception {
        JsonNode t = achar("Porta pivotante");
        assertThat(t.get("categoria").asString()).isEqualTo("VIDRO_TEMPERADO");
        assertThat(t.get("meiaEsquadria").isNull()).isTrue();
    }

    @Test
    void propria_de_aluminio_traz_nome_da_linha_e_decimais_em_texto() throws Exception {
        long linha = jdbc.queryForObject("INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm,"
                + " desconto_altura_cm) VALUES ('Linha Listagem', 38, 3, 4) RETURNING id", Long.class);
        try {
            jdbc.update("INSERT INTO tipologias (nome, categoria, folhas, modelo, propria, linha_aluminio_id,"
                    + " trespasse_cm, desconto_altura_cm, meia_esquadria) VALUES ('Minha janela', 'ALUMINIO', 2,"
                    + " 'JANELA', true, ?, 3.0, 4.5, false)", linha);
            JsonNode t = achar("Minha janela");
            assertThat(t.get("propria").asBoolean()).isTrue();
            assertThat(t.get("linhaAluminioId").asLong()).isEqualTo(linha);
            assertThat(t.get("linhaAluminioNome").asString()).isEqualTo("Linha Listagem");
            assertThat(t.get("trespasseCm").asString()).isEqualTo("3.0");
            assertThat(t.get("descontoAlturaCm").asString()).isEqualTo("4.5");
            assertThat(t.get("meiaEsquadria").asBoolean()).isFalse();
        } finally {
            jdbc.update("DELETE FROM tipologias WHERE propria");
            jdbc.update("DELETE FROM linhas_aluminio WHERE id = ?", linha);
        }
    }

    private JsonNode achar(String nome) throws Exception {
        for (JsonNode t : corpo(chamar(get("/api/tipologias"))).get("dados")) {
            if (nome.equals(t.get("nome").asString())) {
                return t;
            }
        }
        throw new AssertionError("Tipologia não listada: " + nome);
    }
}
