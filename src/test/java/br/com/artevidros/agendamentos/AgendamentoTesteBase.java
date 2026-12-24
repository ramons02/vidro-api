package br.com.artevidros.agendamentos;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.agendamentos.RelogioAgenda;
import br.com.artevidros.planocorte.PlanoCorteTesteBase;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes da agenda (HU-20): relógio fixo em quarta-feira, 23/12/2026, 10:00, e atalhos de chamada. */
public abstract class AgendamentoTesteBase extends PlanoCorteTesteBase {
    protected static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 23, 10, 0);
    protected static final String ENDERECO = "Rua das Acácias, 120, Belo Horizonte";

    @MockitoBean
    protected RelogioAgenda relogio;

    @BeforeEach
    void fixarRelogio() {
        fixar(AGORA);
    }

    protected void fixar(LocalDateTime agora) {
        when(relogio.agora()).thenReturn(agora);
        when(relogio.hoje()).thenReturn(agora.toLocalDate());
    }

    protected static String corpoAg(String tipo, Long cliente, Long orcamento, String data, String hora, String endereco,
            String observacao) {
        return "{" + (tipo == null ? "" : "\"tipo\":\"" + tipo + "\",") + (cliente == null ? "" : "\"clienteId\":" + cliente + ",")
                + (orcamento == null ? "" : "\"orcamentoId\":" + orcamento + ",")
                + (data == null ? "" : "\"data\":\"" + data + "\",") + (hora == null ? "" : "\"hora\":\"" + hora + "\",")
                + (observacao == null ? "" : "\"observacao\":\"" + observacao + "\",")
                + "\"endereco\":" + (endereco == null ? "null" : "\"" + endereco + "\"") + "}";
    }

    protected MvcResult criarBruto(String tipo, Long cliente, Long orcamento, String data, String hora) throws Exception {
        return chamarJson(post("/api/agendamentos"), corpoAg(tipo, cliente, orcamento, data, hora, ENDERECO, null));
    }

    /** Medição do cliente padrão, sem orçamento; devolve o id. */
    protected long marcar(String data, String hora) throws Exception {
        return corpo(criarBruto("MEDICAO", clienteId, null, data, hora)).get("dados").get("id").asLong();
    }

    protected MvcResult editarBruto(long id, String corpo) throws Exception {
        return chamarJson(put("/api/agendamentos/" + id), corpo);
    }

    protected MvcResult cancelarBruto(long id) throws Exception {
        return chamar(post("/api/agendamentos/" + id + "/cancelar"));
    }

    protected JsonNode listar(String query) throws Exception {
        return corpo(chamar(get("/api/agendamentos" + query))).get("dados");
    }

    protected JsonNode proximos(String query) throws Exception {
        return corpo(chamar(get("/api/agendamentos/proximos" + query))).get("dados");
    }

    /** Orçamento Aprovado de um cliente novo (telefone preenchido para o envio). */
    protected long obraDe(String cliente, String descricao, String valor) throws Exception {
        long c = cadastrarCliente(cliente);
        jdbc.update("UPDATE clientes SET telefone = '31988221010', telefone_cif = NULL, telefone_idx = NULL WHERE id = ?", c);
        long id = criar(corpoOrcamento(c, descricao, null, umItem())).get("id").asLong();
        enviar(id);
        chamar(post("/api/orcamentos/" + id + "/aprovar"));
        jdbc.update("UPDATE orcamentos SET valor_total = ?::numeric WHERE id = ?", valor, id);
        return id;
    }

    protected int total() {
        return jdbc.queryForObject("SELECT count(*) FROM agendamentos", Integer.class);
    }
}
