package br.com.artevidros.privacidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.privacidade.IPrivacidadeService;
import br.com.artevidros.contratos.DocumentosTesteBase;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-32 (FR-018 a FR-021, FR-023, SC-007): rotas de privacidade, relatório de acesso, solicitações e eliminação. */
class PrivacidadeApiTest extends DocumentosTesteBase {
    @Autowired
    IPrivacidadeService servico;

    private String hoje() {
        return LocalDate.now().toString();
    }

    private MvcResult solicitar(String tipo, String titularTipo, Object titularId, String recebida) throws Exception {
        return chamarJson(post("/api/privacidade/solicitacoes"), "{\"tipo\":\"" + tipo + "\",\"titularTipo\":\"" + titularTipo
                + "\",\"titularId\":" + titularId + ",\"recebidaEm\":\"" + recebida + "\"}");
    }

    private MvcResult eliminar(String tipo, long id, String confirmacao) throws Exception {
        return chamarJson(post("/api/" + tipo + "/" + id + "/eliminacao"),
                "{\"confirmacao\":\"" + confirmacao + "\",\"recebidaEm\":\"" + hoje() + "\"}");
    }

    private long clienteSemVinculo() throws Exception {
        return corpo(chamarJson(post("/api/clientes"), "{\"nome\":\"Livre Exemplo\",\"telefone\":\"31955554444\"}"))
                .get("dados").get("id").asLong();
    }

    @Test
    void todasAsRotasExigemAdministrador() throws Exception {
        String restrito = tokenRestrito();
        String[][] rotas = {{"GET", "/api/privacidade/situacao"}, {"GET", "/api/privacidade/solicitacoes"},
                {"POST", "/api/privacidade/solicitacoes"}, {"GET", "/api/clientes/1/dados-do-titular"},
                {"POST", "/api/clientes/1/eliminacao"}, {"GET", "/api/fornecedores/1/dados-do-titular"},
                {"POST", "/api/fornecedores/1/eliminacao"}};
        for (String[] r : rotas) {
            var base = "GET".equals(r[0]) ? get(r[1]) : post(r[1]).contentType("application/json").content("{}");
            assertThat(mvc.perform(base).andReturn().getResponse().getStatus()).as(r[1] + " sem token").isEqualTo(401);
            var restritoReq = "GET".equals(r[0]) ? get(r[1]) : post(r[1]).contentType("application/json").content("{}");
            MvcResult res = mvc.perform(restritoReq.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(res.getResponse().getStatus()).as(r[1] + " sessao restrita").isEqualTo(403);
            assertThat(res.getResponse().getHeader("Cache-Control")).contains("no-store");
        }
    }

    @Test
    void situacaoMostraIdentificadorDaChaveECotagensSemValores() throws Exception {
        MvcResult r = chamar(get("/api/privacidade/situacao"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        JsonNode d = corpo(r).get("dados");
        assertThat(d.get("idChave").asString()).hasSize(8);
        assertThat(d.get("fase").asString()).isEqualTo("CONTRAIDO");
        assertThat(d.get("valoresPorChave").get(d.get("idChave").asString()).asLong()).isPositive();
        assertThat(d.get("pendentesMigracao").isNumber()).isTrue();
        assertThat(r.getResponse().getContentAsString()).doesNotContain("chave-de-teste", "maria@exemplo");
    }

    @Test
    void registraSolicitacaoComPrazoDe15DiasSemDadoPessoal() throws Exception {
        MvcResult r = solicitar("ACESSO", "CLIENTE", clienteId, hoje());
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Solicitação registrada.");
        JsonNode lista = corpo(chamar(get("/api/privacidade/solicitacoes"))).get("dados");
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("diasRestantes").asLong()).isEqualTo(15);
        assertThat(lista.get(0).get("tipo").asString()).isEqualTo("ACESSO");
        assertThat(lista.toString()).doesNotContain("Maria", "maria@exemplo", "31988221010");
        assertThat(corpo(chamar(get("/api/privacidade/situacao"))).get("dados").get("solicitacoesAbertas").asLong()).isEqualTo(1);
        String linha = jdbc.queryForObject("SELECT t::text FROM solicitacoes_titular t", String.class);
        assertThat(linha).doesNotContain("Maria", "maria@exemplo");
    }

    @Test
    void prazoDiminuiComOTempo() throws Exception {
        solicitar("CORRECAO", "CLIENTE", clienteId, LocalDate.now().minusDays(10).toString());
        assertThat(corpo(chamar(get("/api/privacidade/solicitacoes"))).get("dados").get(0).get("diasRestantes").asLong())
                .isEqualTo(5);
    }

    @Test
    void solicitacaoInvalidaRecebe400PorCampo() throws Exception {
        MvcResult r = chamarJson(post("/api/privacidade/solicitacoes"),
                "{\"tipo\":\"X\",\"titularTipo\":\"Y\",\"recebidaEm\":\"" + LocalDate.now().plusDays(3) + "\"}");
        assertThat(status(r)).isEqualTo(400);
        String erros = corpo(r).get("erros").toString();
        assertThat(erros).contains("\"campo\":\"tipo\"", "\"campo\":\"titularTipo\"", "\"campo\":\"titularId\"",
                "\"campo\":\"recebidaEm\"");
        assertThat(status(solicitar("ACESSO", "CLIENTE", 987654, hoje()))).isEqualTo(400);
    }

    @Test
    void relatorioDeAcessoTrazOsDadosDoTitularESeusDocumentos() throws Exception {
        gerarContrato(",\"contratanteComplemento\":\"Apto 12\"");
        recibo("10.00");
        solicitar("ACESSO", "CLIENTE", clienteId, hoje());
        Instant inicio = Instant.now();
        MvcResult r = chamar(get("/api/clientes/" + clienteId + "/dados-do-titular"));
        assertThat(Duration.between(inicio, Instant.now())).isLessThan(Duration.ofSeconds(5));
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        JsonNode d = corpo(r).get("dados");
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Dados do titular.");
        assertThat(d.get("cadastro").get("nome").asString()).isEqualTo("Maria Fernandes");
        assertThat(d.get("cadastro").get("telefone").asString()).isEqualTo("31988221010");
        assertThat(d.get("orcamentos")).hasSize(1);
        assertThat(d.get("contratos")).hasSize(1);
        assertThat(d.get("recibos")).hasSize(1);
        assertThat(d.has("agendamentos")).isTrue();
        assertThat(d.has("lancamentos")).isTrue();
        assertThat(d.get("orcamentos").toString()).doesNotContain("Box de banheiro");
        assertThat(corpo(chamar(get("/api/privacidade/solicitacoes"))).get("dados").get(0).get("resultado").asString())
                .isEqualTo("ATENDIDA");
        MvcResult arquivo = chamar(get("/api/clientes/" + clienteId + "/dados-do-titular").param("formato", "arquivo"));
        assertThat(arquivo.getResponse().getHeader("Content-Disposition")).contains("attachment", ".json");
    }

    @Test
    void relatorioDeFornecedorETitularInexistente() throws Exception {
        long f = jdbc.queryForObject("INSERT INTO fornecedores (nome, telefone_cif) VALUES ('Forn Exemplo', ?) RETURNING id",
                Long.class, cif("3133334444"));
        MvcResult r = chamar(get("/api/fornecedores/" + f + "/dados-do-titular"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("cadastro").get("nome").asString()).isEqualTo("Forn Exemplo");
        MvcResult nao = chamar(get("/api/clientes/999999/dados-do-titular"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Cadastro não encontrado.");
        assertThat(status(chamar(get("/api/materiais/1/dados-do-titular")))).isEqualTo(404);
    }

    @Test
    void eliminacaoExigeConfirmacaoDigitada() throws Exception {
        long id = clienteSemVinculo();
        MvcResult r = eliminar("clientes", id, "eliminar");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Digite ELIMINAR para confirmar.");
        assertThat(status(chamar(get("/api/clientes/" + id)))).isEqualTo(200);
        MvcResult nao = eliminar("clientes", 999999, "ELIMINAR");
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Cadastro não encontrado.");
    }

    @Test
    void clienteSemVinculoEApagadoDeVezEAInformadoAaBaseIncremental() throws Exception {
        long id = clienteSemVinculo();
        solicitar("ELIMINACAO", "CLIENTE", id, hoje());
        MvcResult r = eliminar("clientes", id, "ELIMINAR");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("resultado").asString()).isEqualTo("ELIMINADO");
        assertThat(corpo(r).get("dados").has("reterAte")).isFalse();
        assertThat(status(chamar(get("/api/clientes/" + id)))).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sincronizacao_removidos WHERE entidade = 'clientes'"
                + " AND entidade_id = ?", Long.class, id)).isEqualTo(1);
        JsonNode pedido = corpo(chamar(get("/api/privacidade/solicitacoes"))).get("dados").get(0);
        assertThat(pedido.get("resultado").asString()).isEqualTo("ELIMINADO");
        assertThat(pedido.get("diasRestantes").isNull()).isTrue();
    }

    @Test
    void eliminacaoSemPedidoPreviResgistraOPedidoJaAtendido() throws Exception {
        long id = clienteSemVinculo();
        eliminar("clientes", id, "ELIMINAR");
        JsonNode lista = corpo(chamar(get("/api/privacidade/solicitacoes"))).get("dados");
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("tipo").asString()).isEqualTo("ELIMINACAO");
    }

    @Test
    void clienteComDocumentosFiscaisEAnonimizadoERetemODocumentoAteOFimDoPrazo() throws Exception {
        chamarJson(put("/api/clientes/" + clienteId), "{\"nome\":\"Maria Fernandes\",\"telefone\":\"31988221010\","
                + "\"email\":\"maria@exemplo.com.br\",\"endereco\":\"Rua das Flores, 100\",\"documento\":\"52998224725\"}");
        gerarContrato("");
        recibo("10.00");
        MvcResult r = eliminar("clientes", clienteId, "ELIMINAR");
        assertThat(status(r)).isEqualTo(200);
        JsonNode d = corpo(r).get("dados");
        assertThat(d.get("resultado").asString()).isEqualTo("ANONIMIZADO");
        assertThat(LocalDate.parse(d.get("reterAte").asString())).isEqualTo(LocalDate.now().plusYears(5));

        JsonNode c = corpo(chamar(get("/api/clientes/" + clienteId))).get("dados");
        assertThat(c.get("nome").asString()).isEqualTo("Cadastro anonimizado");
        assertThat(c.get("telefone").isNull()).isTrue();
        assertThat(c.get("email").isNull()).isTrue();
        assertThat(c.get("endereco").isNull()).isTrue();
        assertThat(c.get("ativo").asBoolean()).isFalse();
        assertThat(corpo(chamar(get("/api/clientes/" + clienteId + "/documento"))).get("dados").get("documento").asString())
                .isEqualTo("52998224725");
        // contrato e recibo emitidos seguem com o nome, até o fim da retenção
        assertThat(ler(jdbc.queryForObject("SELECT contratante_nome_cif FROM contratos", String.class))).isEqualTo("Maria Fernandes");
        assertThat(ler(jdbc.queryForObject("SELECT cliente_nome_cif FROM recibos", String.class))).isEqualTo("Maria Fernandes");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes WHERE nome_idx IS NOT NULL AND id = ?", Long.class,
                clienteId)).isZero();
        assertThat(jdbc.queryForObject("SELECT atualizado_em > now() - interval '1 minute' FROM clientes WHERE id = ?",
                Boolean.class, clienteId)).isTrue();

        // fim da retenção: anonimiza tudo
        jdbc.update("UPDATE solicitacoes_titular SET reter_ate = current_date - 1");
        assertThat(servico.concluirRetencoes()).isEqualTo(1);
        assertThat(ler(jdbc.queryForObject("SELECT contratante_nome_cif FROM contratos", String.class)))
                .isEqualTo("Cadastro anonimizado");
        assertThat(ler(jdbc.queryForObject("SELECT cliente_nome_cif FROM recibos", String.class))).isEqualTo("Cadastro anonimizado");
        assertThat(jdbc.queryForObject("SELECT documento IS NULL FROM clientes WHERE id = ?", Boolean.class, clienteId)).isTrue();
        assertThat(corpo(chamar(get("/api/privacidade/solicitacoes"))).get("dados").get(0).get("resultado").asString())
                .isEqualTo("ELIMINADO");
        assertThat(servico.concluirRetencoes()).isZero();
    }

    @Test
    void clienteSoComOrcamentoEmAndamentoEAnonimizadoSemReter() throws Exception {
        long id = clienteSemVinculo();
        jdbc.update("INSERT INTO orcamentos (id_local, cliente_id, descricao_cif) VALUES (gen_random_uuid(), ?, ?)", id, cif("Rascunho"));
        JsonNode d = corpo(eliminar("clientes", id, "ELIMINAR")).get("dados");
        assertThat(d.get("resultado").asString()).isEqualTo("ANONIMIZADO");
        assertThat(d.has("reterAte")).isFalse();
    }

    @Test
    void fornecedorSemVinculoEApagadoEComVinculoAnonimizado() throws Exception {
        long removidosAntes = jdbc.queryForObject("SELECT count(*) FROM sincronizacao_removidos WHERE entidade = 'fornecedores'",
                Long.class);
        long livre = jdbc.queryForObject("INSERT INTO fornecedores (nome, telefone_cif) VALUES ('Forn Livre', ?) RETURNING id",
                Long.class, cif("3133334444"));
        assertThat(corpo(eliminar("fornecedores", livre, "ELIMINAR")).get("dados").get("resultado").asString())
                .isEqualTo("ELIMINADO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sincronizacao_removidos WHERE entidade = 'fornecedores'",
                Long.class)).isEqualTo(removidosAntes + 1);

        long usado = jdbc.queryForObject("INSERT INTO fornecedores (nome, telefone_cif, whatsapp_cif) VALUES ('Joao Autonomo', ?,"
                + " ?) RETURNING id", Long.class, cif("3133334444"), cif("31999990000"));
        jdbc.update("INSERT INTO materiais (nome, nome_busca, categoria, unidade, preco, fornecedor_id) VALUES ('Mat X', 'mat x',"
                + " 'VIDRO', 'M2', 10, ?)", usado);
        MvcResult r = chamarJson(post("/api/fornecedores/" + usado + "/eliminacao"),
                "{\"confirmacao\":\"ELIMINAR\",\"recebidaEm\":\"" + hoje() + "\",\"pessoaFisica\":true}");
        assertThat(corpo(r).get("dados").get("resultado").asString()).isEqualTo("ANONIMIZADO");
        JsonNode f = corpo(chamar(get("/api/fornecedores/" + usado))).get("dados");
        assertThat(f.get("nome").asString()).startsWith("Fornecedor anonimizado");
        assertThat(f.get("whatsapp").isNull()).isTrue();
        assertThat(f.get("telefone").asString()).isEqualTo("0000000000");
    }

    @Test
    void correcaoAvisaDosDocumentosJaEmitidosEElesNaoMudam() throws Exception {
        gerarContrato("");
        recibo("10.00");
        MvcResult r = chamarJson(put("/api/clientes/" + clienteId), "{\"nome\":\"Maria F. Corrigida\"}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("documentosJaEmitidos").asInt()).isEqualTo(2);
        assertThat(corpo(r).get("dados").get("nome").asString()).isEqualTo("Maria F. Corrigida");
        assertThat(ler(jdbc.queryForObject("SELECT contratante_nome_cif FROM contratos", String.class))).isEqualTo("Maria Fernandes");
        assertThat(ler(jdbc.queryForObject("SELECT cliente_nome_cif FROM recibos", String.class))).isEqualTo("Maria Fernandes");
    }

    @Test
    void correcaoDeFornecedorAvisaDosDocumentosJaEmitidosEElesNaoMudam() throws Exception {
        long f = corpo(chamarJson(post("/api/fornecedores"), "{\"nome\":\"Forn Corrigir\",\"telefone\":\"3133334444\","
                + "\"categorias\":[\"VIDRO\"],\"prazoMedioDias\":3}")).get("dados").get("id").asLong();
        jdbc.update("INSERT INTO envios_tempera (orcamento_id, fornecedor_id, canal, usuario_id) VALUES (?, ?, 'PDF',"
                + " (SELECT min(id) FROM usuarios))", orcamentoId, f);
        MvcResult r = chamarJson(put("/api/fornecedores/" + f), "{\"nome\":\"Forn Corrigido\",\"telefone\":\"3133335555\","
                + "\"categorias\":[\"VIDRO\"],\"prazoMedioDias\":3}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("documentosJaEmitidos").asInt()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_tempera WHERE fornecedor_id = ?", Long.class, f))
                .isEqualTo(1);
        // o detalhe e a lista não trazem o aviso (só a resposta da correção)
        assertThat(corpo(chamar(get("/api/fornecedores/" + f))).get("dados").has("documentosJaEmitidos")).isFalse();
    }
}
