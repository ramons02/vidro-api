package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-17 (T017): rotas só do Administrador e nenhum dado do cliente em log. FR-013. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaTest extends PlanoCorteTesteBase {

    private MockHttpServletRequestBuilder[] rotas(long id) {
        return new MockHttpServletRequestBuilder[] {get("/api/plano-corte/" + id), post("/api/plano-corte/" + id + "/pdf"),
                post("/api/plano-corte/" + id + "/envios"), get("/api/parametros-producao"),
                put("/api/parametros-producao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comprimentoBarraCm\":\"600.0\",\"perdaSerraCm\":\"0.3\"}")};
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        long id = aprovadoReferencia();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_plano_corte", Integer.class)).isZero();
    }

    @Test
    void nomeETelefoneDoClienteNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        jdbc.update("UPDATE clientes SET nome = 'Zuleica Quaresma', telefone = '31977776666', nome_cif = NULL, telefone_cif = NULL WHERE id = ?", clienteId);
        long id = aprovadoReferencia();
        planoBruto(id);
        pdfPlanoBruto(id);
        enviarPlanoBruto(id);
        salvarParametrosBruto("abc", "0.3");
        planoBruto(987654L);
        assertThat(saida.getAll()).doesNotContain("Zuleica", "Quaresma", "31977776666");
    }
}
