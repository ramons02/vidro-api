package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

/**
 * HU-32 (T006, FR-015, SC-006): nem o log nem a resposta repetem valor pessoal, nem em violação de unicidade (o DETAIL do
 * banco traz o valor) nem nas rotas de privacidade.
 */
@ExtendWith(OutputCaptureExtension.class)
class LogsSemDadosPessoaisTest extends ClienteTesteBase {
    private static final String[] SENTINELAS = {"Sentinela Logs", "31977770000", "sentinela.logs@exemplo.com.br",
            "Rua Sentinela Logs", "52998224725"};

    @Test
    void fluxosDeClienteEPrivacidadeNaoVazamNoLog(CapturedOutput saida) throws Exception {
        String corpo = corpo("Sentinela Logs", "31977770000", "sentinela.logs@exemplo.com.br", "Rua Sentinela Logs", "BH");
        long id = corpo(chamarJson(post("/api/clientes"), corpo)).get("dados").get("id").asLong();
        chamarJson(put("/api/clientes/" + id), "{\"nome\":\"Sentinela Logs\",\"documento\":\"52998224725\"}");
        chamarJson(post("/api/clientes"), "{\"nome\":\"Sentinela Logs\",\"documento\":\"52998224725\"}");
        chamarJson(post("/api/clientes/busca"), "{\"termo\":\"sentinela.logs@exemplo.com.br\"}");
        chamar(get("/api/clientes/" + id + "/documento"));
        chamar(get("/api/clientes/" + id + "/dados-do-titular"));
        chamarJson(post("/api/privacidade/solicitacoes"), "{\"tipo\":\"ACESSO\",\"titularTipo\":\"CLIENTE\",\"titularId\":" + id
                + ",\"recebidaEm\":\"" + java.time.LocalDate.now() + "\"}");
        chamarJson(post("/api/clientes/" + id + "/eliminacao"), "{\"confirmacao\":\"ELIMINAR\",\"recebidaEm\":\""
                + java.time.LocalDate.now() + "\"}");
        assertThat(saida.getAll()).doesNotContain(SENTINELAS);
    }

    @Test
    void violacaoDeUnicidadeNaoRepeteOValorNemNoLogNemNaResposta(CapturedOutput saida) {
        var handler = new br.com.artevidros.core.exceptions.GlobalExceptionHandler();
        var erro = new DuplicateKeyException("PreparedStatementCallback; SQL [INSERT INTO usuarios (email) VALUES (?)];"
                + " ERROR: duplicate key value violates unique constraint \"uk_x\"\n  Detail: Key (email)=(sentinela.logs@exemplo.com.br)"
                + " already exists.", new java.sql.SQLException("Key (email)=(sentinela.logs@exemplo.com.br) already exists.",
                        "23505"));
        var resposta = handler.handleBanco(erro);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(String.valueOf(resposta.getBody())).doesNotContain("sentinela.logs", "INSERT");
        assertThat(saida.getAll()).contains("sqlstate=23505").doesNotContain("sentinela.logs", "INSERT INTO");
    }
}
