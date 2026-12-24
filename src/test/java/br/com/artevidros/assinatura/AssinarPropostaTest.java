package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-14 (T006): registro da assinatura com os dados da trilha. FR-004, SC-003, CA-4. */
class AssinarPropostaTest extends AssinaturaTesteBase {

    @Test
    void registraComTodosOsDadosDaTrilha() throws Exception {
        long id = orcamentoEnviado();
        byte[] png = ImagensTeste.traco();
        OffsetDateTime antes = OffsetDateTime.now().minusSeconds(2);
        MvcResult r = assinarBruto(id, png);
        assertThat(status(r)).isEqualTo(201);
        JsonNode corpo = corpo(r);
        assertThat(corpo.get("mensagem").asString()).isEqualTo("Proposta assinada.");
        JsonNode dto = corpo.get("dados");
        assertThat(dto.get("assinadoPor").asString()).isEqualTo("Maria Fernandes");
        assertThat(dto.get("codigoVerificacao").asString()).matches("[0-9A-F]{4}(-[0-9A-F]{4}){3}");
        assertThat(dto.get("assinadoEmTexto").asString()).matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}");
        assertThat(dto.get("imagemPng").asString()).isEqualTo(java.util.Base64.getEncoder().encodeToString(png));
        assertThat(dto.has("ip")).isFalse();
        assertThat(dto.has("aparelho")).isFalse();
        assertThat(dto.has("documentoHash")).isFalse();

        var linha = jdbc.queryForMap("SELECT * FROM assinaturas_proposta WHERE orcamento_id = ?", id);
        assertThat(ler((String) linha.get("assinado_por_cif"))).isEqualTo("Maria Fernandes");
        assertThat(ler((String) linha.get("ip_cif"))).isEqualTo(IP);
        assertThat(ler((String) linha.get("aparelho_cif"))).isEqualTo(APARELHO);
        assertThat(java.util.Base64.getDecoder().decode(ler((String) linha.get("imagem_cif")))).isEqualTo(png);
        assertThat(linha.get("imagem_sha256").toString().trim()).isEqualTo(sha256(png));
        String docHash = jdbc.queryForObject("SELECT hash_sha256 FROM propostas_pdf WHERE orcamento_id = ? AND versao = 1",
                String.class, id).trim();
        assertThat(linha.get("documento_hash").toString().trim()).isEqualTo(docHash);
        assertThat(linha.get("codigo_verificacao").toString().trim()).hasSize(16);
        OffsetDateTime em = jdbc.queryForObject("SELECT assinado_em FROM assinaturas_proposta WHERE orcamento_id = ?",
                OffsetDateTime.class, id);
        assertThat(Duration.between(antes, em).abs()).isLessThan(Duration.ofMinutes(1));
    }

    @Test
    void aparelhoETruncadoEm300() throws Exception {
        long id = orcamentoEnviado();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/orcamentos/" + id + "/assinatura").header("Authorization", "Bearer " + token)
                .header("User-Agent", "A".repeat(500)).contentType("application/json")
                .content(corpoAssinatura(ImagensTeste.traco()))).andReturn();
        assertThat(ler(jdbc.queryForObject("SELECT aparelho_cif FROM assinaturas_proposta WHERE orcamento_id = ?",
                String.class, id))).hasSize(300);
    }

    @Test
    void imagemInvalidaRecebe400SemGravar() throws Exception {
        long id = orcamentoEnviado();
        for (byte[] ruim : new byte[][] {ImagensTeste.transparente(600, 220), ImagensTeste.jpeg(), new byte[0]}) {
            MvcResult r = assinarBruto(id, ruim);
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Assinatura inválida. Desenhe novamente.");
        }
        assertThat(totalAssinaturas(id)).isZero();
    }

    @Test
    void corpoSemImagemRecebe400() throws Exception {
        long id = orcamentoEnviado();
        MvcResult r = chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/orcamentos/" + id + "/assinatura"), "{}");
        assertThat(status(r)).isEqualTo(400);
        assertThat(totalAssinaturas(id)).isZero();
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        MvcResult r = assinarBruto(987654321L);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }
}
