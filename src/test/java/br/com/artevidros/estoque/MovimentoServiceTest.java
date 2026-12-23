package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-25 (T005): entrada e saída. FR-003, CA-2. */
class MovimentoServiceTest extends EstoqueTesteBase {

    @Test
    void entradaESaidaAtualizamAQuantidadeEGuardamOMovimento() throws Exception {
        long id = item(perfil("Perfil exemplo"), "2");
        MvcResult e = movimentar(id, "ENTRADA", "10", hoje().toString(), "Compra exemplo");
        assertThat(status(e)).isEqualTo(201);
        assertThat(mensagem(e)).isEqualTo("Movimento registrado.");
        assertThat(dados(e).get("quantidade").decimalValue()).isEqualByComparingTo("10");

        MvcResult s = movimentar(id, "SAIDA", "4", null, "Obra exemplo");
        assertThat(status(s)).isEqualTo(201);
        assertThat(dados(s).get("quantidade").decimalValue()).isEqualByComparingTo("6");
        assertThat(saldo(id)).isEqualByComparingTo("6");

        Map<String, Object> m = jdbc.queryForMap(
                "SELECT * FROM estoque_movimentos WHERE tipo = 'SAIDA'");
        assertThat(m.get("saldo_apos")).isEqualTo(new java.math.BigDecimal("6.000"));
        assertThat(m.get("quantidade")).isEqualTo(new java.math.BigDecimal("4.000"));
        assertThat(m.get("observacao")).isEqualTo("Obra exemplo");
        assertThat(m.get("usuario_id")).isEqualTo(
                jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, DONO));
        assertThat(m.get("data_movimento")).isNotNull();
    }

    @Test
    void aceitaVirgulaComoPontoNoJsonNumerico() throws Exception {
        long id = item(vidro("Incolor 8mm"), "0");
        assertThat(status(entrada(id, "2.5"))).isEqualTo(201);
        assertThat(status(saida(id, "0.75"))).isEqualTo(201);
        assertThat(saldo(id)).isEqualByComparingTo("1.75");
    }

    @Test
    void tipoInvalidoRecebe400() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        assertThat(status(movimentar(id, "AJUSTE", "1", null, null))).isEqualTo(400);
        assertThat(saldo(id)).isEqualByComparingTo("0");
    }

    @Test
    void observacaoAcimaDe200CaracteresRecebe400() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        MvcResult r = movimentar(id, "ENTRADA", "1", null, "x".repeat(201));
        assertThat(status(r)).isEqualTo(400);
        assertThat(mensagem(r)).isEqualTo("A observação deve ter no máximo 200 caracteres.");
    }

    @Test
    void quantidadeInvalidaRecebe400() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        MvcResult r = entrada(id, "1.5");
        assertThat(status(r)).isEqualTo(400);
        assertThat(mensagem(r)).isEqualTo("Esta unidade aceita apenas quantidades inteiras.");
        assertThat(status(entrada(id, "0"))).isEqualTo(400);
    }

    @Test
    void itemInexistenteOuInativoRecebe404() throws Exception {
        assertThat(status(entrada(999999, "1"))).isEqualTo(404);
        long id = item(ferragem("Fecho exemplo"), "0");
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/estoque/" + id + "/toggle-status"));
        MvcResult r = entrada(id, "1");
        assertThat(status(r)).isEqualTo(404);
        assertThat(mensagem(r)).isEqualTo("Item de estoque não encontrado.");
    }

    @Test
    void respostaTrazOItemAtualizado() throws Exception {
        long id = item(perfil("Perfil exemplo"), "5");
        JsonNode d = dados(entrada(id, "3"));
        assertThat(d.get("nome").asString()).isEqualTo("Perfil exemplo");
        assertThat(d.get("unidade").asString()).isEqualTo("barra");
        assertThat(d.get("baixo").asBoolean()).isTrue();
        assertThat(status(chamar(get("/api/estoque/" + id)))).isEqualTo(200);
    }
}
