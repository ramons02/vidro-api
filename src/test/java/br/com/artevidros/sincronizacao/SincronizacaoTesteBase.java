package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.orcamentos.OrcamentoTesteBase;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes da sincronização (HU-22): dois aparelhos, montagem de operações e atalhos de envio. */
public abstract class SincronizacaoTesteBase extends OrcamentoTesteBase {
    protected static final UUID APARELHO_A = UUID.fromString("7b0c9d0e-0000-4000-8000-00000000000a");
    protected static final UUID APARELHO_B = UUID.fromString("7b0c9d0e-0000-4000-8000-00000000000b");

    @BeforeEach
    void limparRemocoes() {
        jdbc.update("DELETE FROM sincronizacao_removidos");
    }

    /** Agora, com precisão de milissegundos, deslocado em minutos. */
    protected static OffsetDateTime em(long minutos) {
        return OffsetDateTime.now().plusMinutes(minutos).truncatedTo(ChronoUnit.MILLIS);
    }

    /** Operação em JSON; campos nulos ficam de fora. */
    protected static String op(UUID chave, String tipo, String idLocal, Long orcamentoId, Integer versaoBase,
            OffsetDateTime editadoEm, String previa, String dados) {
        return "{\"chave\":\"" + chave + "\",\"tipo\":\"" + tipo + "\""
                + (idLocal == null ? "" : ",\"idLocal\":\"" + idLocal + "\"")
                + (orcamentoId == null ? "" : ",\"orcamentoId\":" + orcamentoId)
                + (versaoBase == null ? "" : ",\"versaoBase\":" + versaoBase)
                + (editadoEm == null ? "" : ",\"editadoEm\":\"" + editadoEm + "\"")
                + (previa == null ? "" : ",\"valorTotalPrevia\":\"" + previa + "\"")
                + (dados == null ? "" : ",\"dados\":" + dados) + "}";
    }

    protected String dadosOrcamento(String descricao) {
        return corpoOrcamento(clienteId, descricao, null, umItem());
    }

    protected static String corpoLote(UUID aparelho, String... operacoes) {
        return "{\"dispositivoId\":\"" + aparelho + "\",\"operacoes\":[" + String.join(",", operacoes) + "]}";
    }

    protected MvcResult enviarBrutoLote(UUID aparelho, String... operacoes) throws Exception {
        return chamarJson(post("/api/sincronizacao/operacoes"), corpoLote(aparelho, operacoes));
    }

    /** Envia o lote, confere o 200 e devolve a lista de resultados. */
    protected JsonNode enviarLote(UUID aparelho, String... operacoes) throws Exception {
        MvcResult r = enviarBrutoLote(aparelho, operacoes);
        assertThat(status(r)).isEqualTo(200);
        return corpo(r).get("dados");
    }

    protected JsonNode enviarUma(UUID aparelho, String operacao) throws Exception {
        return enviarLote(aparelho, operacao).get(0);
    }

    /** Cria um orçamento pela fila e devolve o resultado. */
    protected JsonNode criarPelaFila(UUID aparelho, UUID idLocal, OffsetDateTime editadoEm, String descricao)
            throws Exception {
        return enviarUma(aparelho, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", idLocal.toString(), null, null, editadoEm, null,
                dadosOrcamento(descricao)));
    }

    /** Salva o rascunho pelo caminho online (soma 1 à versão e marca a edição com o horário do servidor). */
    protected void salvarOnline(long id, int versao, String descricao) throws Exception {
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(dadosOrcamento(descricao), versao));
        assertThat(status(r)).isEqualTo(200);
    }

    protected OffsetDateTime editadoEmDe(long orcamentoId) {
        return jdbc.queryForObject("SELECT editado_em FROM orcamentos WHERE id = ?", OffsetDateTime.class, orcamentoId);
    }

    protected void fixarEditadoEm(long orcamentoId, OffsetDateTime quando) {
        jdbc.update("UPDATE orcamentos SET editado_em = ? WHERE id = ?", quando, orcamentoId);
    }

    protected String descricaoDe(long orcamentoId) {
        return ler(jdbc.queryForObject("SELECT descricao_cif FROM orcamentos WHERE id = ?", String.class, orcamentoId));
    }

    protected int versaoDe(long orcamentoId) {
        return jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, orcamentoId);
    }

    protected int contar(String tabela) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabela, Integer.class);
    }
}
