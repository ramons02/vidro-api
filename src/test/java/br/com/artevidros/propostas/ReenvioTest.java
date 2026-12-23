package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-13 (T015): reenvio e duplo toque. FR-010. */
class ReenvioTest extends PropostaTesteBase {

    @Test
    void reenviarDevolveOMesmoLinkEOMesmoPdfSemMudarOStatus() throws Exception {
        long id = orcamentoMisto();
        JsonNode a = enviar(id);
        var antes = jdbc.queryForMap("SELECT enviado_em, valido_ate, versao FROM orcamentos WHERE id = ?", id);
        byte[] pdfAntes = java.nio.file.Files.readAllBytes(arquivoDoPdf(id));
        JsonNode b = enviar(id);
        assertThat(b.get("linkPublico").asString()).isEqualTo(a.get("linkPublico").asString());
        assertThat(b.get("urlWhatsapp").asString()).isEqualTo(a.get("urlWhatsapp").asString());
        assertThat(b.get("mensagem").asString()).isEqualTo(a.get("mensagem").asString());
        assertThat(b.get("enviadoEm").asString()).isEqualTo(a.get("enviadoEm").asString());
        assertThat(b.get("validoAte").asString()).isEqualTo(a.get("validoAte").asString());
        assertThat(b.get("status").asString()).isEqualTo("ENVIADO");
        assertThat(jdbc.queryForMap("SELECT enviado_em, valido_ate, versao FROM orcamentos WHERE id = ?", id)).isEqualTo(antes);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM proposta_links WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(java.nio.file.Files.readAllBytes(arquivoDoPdf(id))).isEqualTo(pdfAntes);
    }

    @Test
    void aprovadoTambemPodeSerReenviadoSemMudarOStatus() throws Exception {
        long id = orcamentoMisto();
        JsonNode a = enviar(id);
        jdbc.update("UPDATE orcamentos SET status = 'APROVADO', decidido_em = now(), decidido_por = (SELECT min(id) FROM usuarios) WHERE id = ?", id);
        JsonNode b = enviar(id);
        assertThat(b.get("status").asString()).isEqualTo("APROVADO");
        assertThat(b.get("linkPublico").asString()).isEqualTo(a.get("linkPublico").asString());
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("APROVADO");
    }

    @Test
    void duploToqueProcessaOEnvioUmaVez() throws Exception {
        long id = orcamentoMisto();
        var pool = Executors.newFixedThreadPool(4);
        List<String> links = new ArrayList<>();
        try {
            List<Future<String>> tarefas = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                tarefas.add(pool.submit(() -> {
                    var r = enviarBruto(id);
                    assertThat(status(r)).isEqualTo(200);
                    return corpo(r).get("dados").get("linkPublico").asString();
                }));
            }
            for (Future<String> t : tarefas) {
                links.add(t.get());
            }
        } finally {
            pool.shutdown();
        }
        assertThat(new java.util.HashSet<>(links)).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM proposta_links WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
    }
}
