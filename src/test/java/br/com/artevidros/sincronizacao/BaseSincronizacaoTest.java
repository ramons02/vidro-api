package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T004 e T069): base completa e incremental, com removidos. FR-003, FR-022, FR-027. */
class BaseSincronizacaoTest extends SincronizacaoTesteBase {
    private long linhaId;

    @BeforeEach
    void catalogos() {
        jdbc.update("DELETE FROM tipologias WHERE propria = true");
        jdbc.update("DELETE FROM linhas_aluminio");
        linhaId = jdbc.queryForObject("INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm, desconto_altura_cm,"
                + " desconto_vidro_largura_cm, desconto_vidro_altura_cm) VALUES ('Linha Exemplo 25', 38.00, 3.0, 4.0, 1.5, 2.5)"
                + " RETURNING id", Long.class);
        jdbc.update("DELETE FROM sincronizacao_removidos");
    }

    private JsonNode base(String desde) throws Exception {
        var req = get("/api/sincronizacao/base");
        if (desde != null) {
            req = req.param("desde", desde);
        }
        return corpo(chamar(req)).get("dados");
    }

    @Test
    void baseCompletaTrazTudoQueOAparelhoPrecisa() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-5), "Rascunho na base").get("orcamentoId").asLong();
        JsonNode b = base(null);

        assertThat(b.get("completa").asBoolean()).isTrue();
        assertThat(b.get("geradaEm").asString()).isNotBlank();
        assertThat(b.get("clientes")).hasSize(1);
        assertThat(b.get("clientes").get(0).get("nome").asString()).isEqualTo("Maria Teste");
        assertThat(b.get("materiais").get(0).get("preco").asString()).isEqualTo("380.00");
        assertThat(b.get("materiais").get(0).get("categoria").asString()).isEqualTo("VIDRO");
        assertThat(b.get("linhas")).hasSize(1);
        assertThat(b.get("linhas").get(0).get("precoMetro").asString()).isEqualTo("38.00");
        assertThat(b.get("linhas").get(0).get("descontoVidroLarguraCm").asString()).isEqualTo("1.5");
        assertThat(b.get("tipologias").size()).isGreaterThan(0);
        assertThat(b.get("orcamentos")).hasSize(1);
        assertThat(b.get("orcamentos").get(0).get("orcamento").get("id").asLong()).isEqualTo(id);
        assertThat(b.get("orcamentos").get(0).get("editadoEm").asString()).isNotBlank();
        assertThat(b.get("removidos").get("clientes")).isEmpty();
        assertThat(b.get("avisos")).isEmpty();
    }

    @Test
    void materialTrazEspessuraETemperado() throws Exception {
        jdbc.update("UPDATE materiais SET espessura_mm = 8, temperado = true WHERE id = ?", vidroId);
        JsonNode m = base(null).get("materiais").get(0);
        assertThat(m.get("espessuraMm").asInt()).isEqualTo(8);
        assertThat(m.get("temperado").asBoolean()).isTrue();
    }

    @Test
    void tipologiaTrazTodosOsCamposDoDto() throws Exception {
        JsonNode t = base(null).get("tipologias").get(0);
        assertThat(t.propertyNames()).contains("id", "nome", "categoria", "folhas", "modelo", "propria", "linhaAluminioId",
                "linhaAluminioNome", "trespasseCm", "descontoAlturaCm", "meiaEsquadria", "dataHoraCriacao");
    }

    @Test
    void clienteTrazSoONecessario() throws Exception {
        jdbc.update("UPDATE clientes SET email = 'a@exemplo.com.br', telefone = '31900000000', email_cif = NULL, telefone_cif = NULL WHERE id = ?", clienteId);
        JsonNode c = base(null).get("clientes").get(0);
        assertThat(c.propertyNames()).containsExactlyInAnyOrder("id", "nome", "telefone", "endereco", "cidade", "tipoDocumento");
    }

    @Test
    void incrementalTrazSoClientesEMateriaisAlteradosDepois() throws Exception {
        jdbc.update("UPDATE clientes SET atualizado_em = now() - interval '2 hours'");
        jdbc.update("UPDATE materiais SET atualizado_em = now() - interval '2 hours'");
        String desde = OffsetDateTime.now().minusHours(1).toString();
        long novo = cadastrarCliente("Cliente Novo");
        JsonNode b = base(desde);

        assertThat(b.get("completa").asBoolean()).isFalse();
        assertThat(b.get("clientes")).hasSize(1);
        assertThat(b.get("clientes").get(0).get("id").asLong()).isEqualTo(novo);
        assertThat(b.get("materiais")).isEmpty();
        // catálogos pequenos e sem horário de alteração confiável vão sempre inteiros
        assertThat(b.get("linhas")).hasSize(1);
        assertThat(b.get("tipologias").size()).isGreaterThan(0);
    }

    @Test
    void incrementalAceitaOMaisDoFusoSemCodificar() throws Exception {
        // "+" na URL chega como espaço
        JsonNode b = corpo(chamar(get("/api/sincronizacao/base?desde=2020-01-01T00:00:00+03:00"))).get("dados");
        assertThat(b.get("completa").asBoolean()).isFalse();
    }

    @Test
    void inativosEExcluidosVemEmRemovidos() throws Exception {
        long outro = cadastrarCliente("Outro Cliente");
        long inativo = cadastrarCliente("Cliente Inativo");
        long apagado = cadastrarCliente("Cliente Apagado");
        String desde = OffsetDateTime.now().minusMinutes(1).toString();
        jdbc.update("UPDATE clientes SET ativo = false, atualizado_em = now() WHERE id = ?", inativo);
        jdbc.update("DELETE FROM clientes WHERE id = ?", apagado);
        long materialApagado = cadastrarMaterial("Material Apagado", "FERRAGEM", "UN", "5.00");
        jdbc.update("DELETE FROM materiais WHERE id = ?", materialApagado);
        jdbc.update("UPDATE linhas_aluminio SET ativo = false WHERE id = ?", linhaId);

        JsonNode removidos = base(desde).get("removidos");
        assertThat(ids(removidos.get("clientes"))).containsExactlyInAnyOrder(inativo, apagado);
        assertThat(ids(removidos.get("materiais"))).containsExactly(materialApagado);
        assertThat(ids(removidos.get("linhas"))).containsExactly(linhaId);
        assertThat(base(desde).get("clientes").toString()).doesNotContain("Cliente Inativo");
        assertThat(ids(base(desde).get("clientes"))).doesNotContain(inativo, apagado);
        assertThat(outro).isPositive();
    }

    @Test
    void orcamentoQueDeixouDeSerRascunhoSaiDaBaseEVemEmRemovidos() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-5), "Vai ser enviado").get("orcamentoId").asLong();
        String desde = OffsetDateTime.now().minusMinutes(1).toString();
        jdbc.update("UPDATE orcamentos SET status = 'ENVIADO', enviado_em = now(), valido_ate = current_date + 15,"
                + " congelado_em = now() WHERE id = ?", id);

        JsonNode completa = base(null);
        assertThat(completa.get("orcamentos")).isEmpty();
        JsonNode incremental = base(desde);
        assertThat(ids(incremental.get("removidos").get("orcamentos"))).containsExactly(id);
    }

    @Test
    void incrementalTrazSoRascunhosAlteradosDepois() throws Exception {
        long velho = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-5), "Velho").get("orcamentoId").asLong();
        jdbc.update("UPDATE orcamentos SET atualizado_em = now() - interval '2 hours' WHERE id = ?", velho);
        String desde = OffsetDateTime.now().minusHours(1).toString();
        long novo = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-1), "Novo").get("orcamentoId").asLong();
        JsonNode orc = base(desde).get("orcamentos");
        assertThat(orc).hasSize(1);
        assertThat(orc.get(0).get("orcamento").get("id").asLong()).isEqualTo(novo);
    }

    @Test
    void dataInvalidaRecebe400() throws Exception {
        assertThat(status(chamar(get("/api/sincronizacao/base").param("desde", "ontem")))).isEqualTo(400);
        assertThat(status(chamar(get("/api/sincronizacao/base").param("dispositivoId", "nao-uuid")))).isEqualTo(400);
    }

    private static java.util.List<Long> ids(JsonNode lista) {
        java.util.List<Long> ids = new java.util.ArrayList<>();
        lista.forEach(n -> ids.add(n.isNumber() ? n.asLong() : n.get("id").asLong()));
        return ids;
    }
}
