package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-16 (T012): linha sem folgas de vidro gera aviso e bloqueia o envio. FR-004. */
class LinhaSemFolgaTest extends TemperaTesteBase {

    private long orcamentoComGold() throws Exception {
        return aprovado(itemEsquadria(vidroId, "200.0", "120.0", 1, janela4, gold, corBranco), itemAvulso());
    }

    @Test
    void avisaEMarcaAPecaComErro() throws Exception {
        long id = orcamentoComGold();
        JsonNode p = projeto(id);
        JsonNode folha = peca(p, itensDe(id).get(0));
        assertThat(folha.get("erro").asString()).isEqualTo("Informe as folgas de vidro da linha Gold 30.");
        assertThat(folha.get("larguraCm").isNull()).isTrue();
        assertThat(p.get("avisos")).hasSize(1);
        assertThat(p.get("avisos").get(0).asString()).isEqualTo("Informe as folgas de vidro da linha Gold 30.");
        assertThat(p.get("podeEnviar").asBoolean()).isFalse();
        assertThat(p.get("areaTotalM2").asString()).isEqualTo("1.60");
    }

    @Test
    void envioEPdfFicamBloqueados() throws Exception {
        long id = orcamentoComGold();
        var envio = enviarTemperaBruto(id, "null", "PDF");
        assertThat(status(envio)).isEqualTo(422);
        assertThat(corpo(envio).get("mensagem").asString()).isEqualTo("Há pendências no projeto para têmpera.");
        assertThat(status(pdfTemperaBruto(id, "null"))).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_tempera", Integer.class)).isZero();
    }

    @Test
    void aLinhaQueGanhaFolgasLiberaNaProximaAbertura() throws Exception {
        long id = orcamentoComGold();
        assertThat(projeto(id).get("podeEnviar").asBoolean()).isFalse();
        jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_largura_cm = 5.0, desconto_vidro_altura_cm = 6.0"
                + " WHERE id = ?", gold);
        JsonNode p = projeto(id);
        assertThat(p.get("podeEnviar").asBoolean()).isTrue();
        JsonNode folha = peca(p, itensDe(id).get(0));
        assertThat(folha.get("larguraCm").asString()).isEqualTo("48.5");
        assertThat(folha.get("alturaCm").asString()).isEqualTo("109.5");
    }
}
