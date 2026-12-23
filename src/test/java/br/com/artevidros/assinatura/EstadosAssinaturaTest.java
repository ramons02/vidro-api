package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-14 (T007): só Enviado e Aprovado assinam, e uma única vez. FR-005. */
class EstadosAssinaturaTest extends AssinaturaTesteBase {
    private static final String MSG_ENVIE = "Envie a proposta para colher a assinatura.";

    @Test
    void rascunhoRecebe409() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = assinarBruto(id);
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_ENVIE);
        assertThat(totalAssinaturas(id)).isZero();
    }

    @Test
    void recusadoRecebe409() throws Exception {
        long id = orcamentoEnviado();
        jdbc.update("UPDATE orcamentos SET status = 'RECUSADO', decidido_em = now(), decidido_por = (SELECT min(id) FROM usuarios) WHERE id = ?", id);
        MvcResult r = assinarBruto(id);
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_ENVIE);
        assertThat(totalAssinaturas(id)).isZero();
    }

    @Test
    void enviadoEAprovadoAceitam() throws Exception {
        long enviado = orcamentoEnviado();
        assertThat(status(assinarBruto(enviado))).isEqualTo(201);
        long aprovado = orcamentoEnviado();
        jdbc.update("UPDATE orcamentos SET status = 'APROVADO', decidido_em = now(), decidido_por = (SELECT min(id) FROM usuarios) WHERE id = ?", aprovado);
        assertThat(status(assinarBruto(aprovado))).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, aprovado)).isEqualTo("APROVADO");
    }

    @Test
    void segundaAssinaturaRecebe409SemCriarOutroRegistro() throws Exception {
        long id = orcamentoEnviado();
        assertThat(status(assinarBruto(id))).isEqualTo(201);
        String codigo = jdbc.queryForObject("SELECT codigo_verificacao FROM assinaturas_proposta WHERE orcamento_id = ?",
                String.class, id);
        MvcResult r = assinarBruto(id, ImagensTeste.traco(500, 200));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Proposta já assinada.");
        assertThat(totalAssinaturas(id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT codigo_verificacao FROM assinaturas_proposta WHERE orcamento_id = ?",
                String.class, id)).isEqualTo(codigo);
    }
}
