package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-09 (T005): validação do cadastro. FR-003, FR-006, FR-010, FR-014, CA-6 e SC-005. */
class TipologiaValidationTest extends TipologiaTesteBase {

    private void recusa(String corpo, String campo, String mensagem) throws Exception {
        MvcResult r = cadastrar(corpo);
        assertThat(status(r)).isEqualTo(400);
        JsonNode j = corpo(r);
        assertThat(j.get("mensagem").asString()).isEqualTo(mensagem);
        boolean achou = false;
        for (JsonNode e : j.get("erros")) {
            if (campo.equals(e.get("campo").asString()) && mensagem.equals(e.get("mensagem").asString())) {
                achou = true;
            }
        }
        assertThat(achou).as("erro do campo " + campo).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE propria", Integer.class)).isZero();
    }

    private static String vidro(String nome, String categoria, Integer folhas, String modelo) {
        return corpo(nome, categoria, folhas, modelo, null, null, null, null);
    }

    @Test
    void nomeVazioOuSoEspacos() throws Exception {
        recusa(vidro(null, "VIDRO_COMUM", 1, "BOX"), "nome", "Informe o nome da tipologia.");
        recusa(vidro("", "VIDRO_COMUM", 1, "BOX"), "nome", "Informe o nome da tipologia.");
        recusa(vidro("    ", "VIDRO_COMUM", 1, "BOX"), "nome", "Informe o nome da tipologia.");
    }

    @Test
    void nomeAcimaDe80Caracteres() throws Exception {
        recusa(vidro("a".repeat(81), "VIDRO_COMUM", 1, "BOX"), "nome", "O nome deve ter no máximo 80 caracteres.");
    }

    @Test
    void nomeComExatamente80Caracteres() throws Exception {
        assertThat(status(cadastrar(vidro("a".repeat(80), "VIDRO_COMUM", 1, "BOX")))).isEqualTo(201);
    }

    @Test
    void categoriaEModeloInvalidos() throws Exception {
        recusa(vidro("X", "OUTRA", 1, "BOX"), "categoria", "Categoria inválida.");
        recusa(vidro("X", null, 1, "BOX"), "categoria", "Categoria inválida.");
        recusa(vidro("X", "VIDRO_COMUM", 1, "ARCO"), "modelo", "Modelo inválido.");
        recusa(vidro("X", "VIDRO_COMUM", 1, null), "modelo", "Modelo inválido.");
    }

    @Test
    void folhasForaDaFaixa() throws Exception {
        String msg = "O número de folhas deve ser de 1 a 8.";
        recusa(vidro("X", "VIDRO_COMUM", 0, "BOX"), "folhas", msg);
        recusa(vidro("X", "VIDRO_COMUM", 9, "BOX"), "folhas", msg);
        recusa(vidro("X", "VIDRO_COMUM", -1, "BOX"), "folhas", msg);
        recusa(vidro("X", "VIDRO_COMUM", null, "BOX"), "folhas", msg);
    }

    @Test
    void folhasNosLimitesSaoAceitas() throws Exception {
        assertThat(status(cadastrar(vidro("Uma", "VIDRO_COMUM", 1, "BOX")))).isEqualTo(201);
        assertThat(status(cadastrar(vidro("Oito", "VIDRO_COMUM", 8, "BOX")))).isEqualTo(201);
    }

    @Test
    void aluminioExigeLinha() throws Exception {
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", null, null, null, true), "linhaAluminioId",
                "Escolha a linha do perfil.");
    }

    @Test
    void trespasseEDescontoNegativos() throws Exception {
        long linha = inserirLinha("Linha Val", true);
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", linha, "-1", "4", true), "trespasseCm",
                "O trespasse não pode ser negativo.");
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", linha, "3", "-0,5", true), "descontoAlturaCm",
                "O desconto não pode ser negativo.");
    }

    @Test
    void trespasseEDescontoForaDoLimiteOuComMuitasCasas() throws Exception {
        long linha = inserirLinha("Linha Val", true);
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", linha, "100", "4", true), "trespasseCm",
                "Valor fora do limite permitido.");
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", linha, "3,55", "4", true), "trespasseCm",
                "Valor fora do limite permitido.");
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", linha, "3", "abc", true), "descontoAlturaCm",
                "Valor fora do limite permitido.");
        recusa(corpo("X", "ALUMINIO", 2, "JANELA", linha, "3", "99,95", true), "descontoAlturaCm",
                "Valor fora do limite permitido.");
    }

    @Test
    void medidasDeAluminioEnviadasEmVidroNaoSaoValidadas() throws Exception {
        assertThat(status(cadastrar(corpo("Vidro lixo", "VIDRO_TEMPERADO", 2, "PORTA", null, "-5", "abc", true))))
                .isEqualTo(201);
    }
}
