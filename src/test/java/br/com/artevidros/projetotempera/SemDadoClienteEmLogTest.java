package br.com.artevidros.projetotempera;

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

/** HU-16 (T018): rotas só do Administrador e nenhum dado do cliente em log. FR-012. */
@ExtendWith(OutputCaptureExtension.class)
class SemDadoClienteEmLogTest extends TemperaTesteBase {

    private MockHttpServletRequestBuilder[] rotas(long id) {
        return new MockHttpServletRequestBuilder[] {get("/api/projeto-tempera/" + id),
                put("/api/projeto-tempera/" + id + "/itens/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lapidacao\":\"RETA\",\"furosQuantidade\":0}"),
                post("/api/projeto-tempera/" + id + "/atualizar-folgas"),
                post("/api/projeto-tempera/" + id + "/pdf").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fornecedorId\":null}"),
                post("/api/projeto-tempera/" + id + "/envios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fornecedorId\":null,\"canal\":\"PDF\"}")};
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        long id = aprovadoPadrao();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_tempera", Integer.class)).isZero();
    }

    @Test
    void nomeETelefoneDoClienteNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        jdbc.update("UPDATE clientes SET nome = 'Zuleica Quaresma', telefone = '31977776666', nome_cif = NULL, telefone_cif = NULL WHERE id = ?", clienteId);
        long id = aprovadoPadrao();
        projetoBruto(id);
        salvarItemBruto(id, itensDe(id).get(1), "{\"lapidacao\":\"OUTRA\",\"furosQuantidade\":0}");
        atualizarFolgasBruto(id);
        pdfTemperaBruto(id, "null");
        enviarTemperaBruto(id, "null", "PDF");
        enviarTemperaBruto(id, "null", "EMAIL");
        assertThat(saida.getAll()).doesNotContain("Zuleica", "Quaresma", "31977776666");
    }
}
