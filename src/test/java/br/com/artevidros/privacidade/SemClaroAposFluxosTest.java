package br.com.artevidros.privacidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.contratos.DocumentosTesteBase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/**
 * HU-32 (versão final, FR-005, SC-001): depois de fluxos completos pela API (cliente, fornecedor, usuário, assinatura,
 * contrato, recibo, agendamento e sincronização) nenhuma coluna de nenhuma tabela guarda valor pessoal em claro, e as
 * colunas em claro do inventário nem existem mais.
 */
class SemClaroAposFluxosTest extends DocumentosTesteBase {
    private static final List<String> SENTINELAS = List.of("Cliente Varredura Um", "31933332222", "varredura.um@exemplo.com",
            "Rua Varredura 77", "3133335555", "31988887777", "Obs Varredura", "Endereco Agenda Varredura",
            "Referencia Varredura", "Nome Sincronizado Varredura", "usuario.varredura@exemplo.com", "Aparelho Varredura");

    private static final List<String> COLUNAS_EM_CLARO = List.of("clientes.nome", "clientes.nome_busca", "clientes.telefone",
            "clientes.email", "clientes.endereco", "usuarios.email", "fornecedores.telefone", "fornecedores.whatsapp",
            "agendamentos.endereco", "agendamentos.observacao", "contratos.contratante_nome",
            "contratos.contratante_complemento", "contratos.texto", "recibos.cliente_nome", "recibos.referencia",
            "assinaturas_proposta.assinado_por", "assinaturas_proposta.ip", "assinaturas_proposta.aparelho",
            "assinaturas_proposta.imagem_png", "entregas_obra.assinatura_png", "orcamentos.descricao",
            "lancamentos_financeiros.descricao", "vendas_externas.descricao", "sincronizacao_operacoes.resposta");

    @Test
    void nenhumaColunaGuardaValorPessoalEmClaroDepoisDosFluxos() throws Exception {
        // cliente
        MvcResult c = chamarJson(put("/api/clientes/" + clienteId), "{\"nome\":\"Cliente Varredura Um\","
                + "\"telefone\":\"31933332222\",\"email\":\"varredura.um@exemplo.com\",\"endereco\":\"Rua Varredura 77\"}");
        assertThat(status(c)).isEqualTo(200);
        // fornecedor
        assertThat(status(chamarJson(post("/api/fornecedores"), "{\"nome\":\"Forn Varredura\",\"telefone\":\"3133335555\","
                + "\"whatsapp\":\"31988887777\",\"categorias\":[\"VIDRO\"],\"prazoMedioDias\":3}"))).isEqualTo(201);
        // usuário
        usuarios.criarAdministrador("Usuario Varredura", "usuario.varredura@exemplo.com", "SenhaVarredura123");
        // contrato e recibo (orçamento aprovado do ciclo)
        assertThat(gerarContratoBruto(orcamentoId, "").getResponse().getStatus()).isEqualTo(201);
        assertThat(status(reciboBruto(orcamentoId, "10.00", "Referencia Varredura", LocalDate.now().toString())))
                .isEqualTo(201);
        // assinatura de outra proposta enviada
        long enviada = orcamentoMisto();
        enviar(enviada);
        MvcResult a = mvc.perform(post("/api/orcamentos/" + enviada + "/assinatura").header("Authorization", "Bearer " + token)
                .header("X-Forwarded-For", "203.0.113.7").header("User-Agent", "Aparelho Varredura")
                .contentType("application/json").content("{\"imagemPng\":\"" + java.util.Base64.getEncoder()
                        .encodeToString(br.com.artevidros.assinatura.ImagensTeste.traco()) + "\"}"))
                .andReturn();
        assertThat(status(a)).isEqualTo(201);
        // agendamento
        assertThat(status(chamarJson(post("/api/agendamentos"), "{\"tipo\":\"MEDICAO\",\"clienteId\":" + clienteId
                + ",\"data\":\"" + LocalDate.now().plusDays(20) + "\",\"hora\":\"10:00\","
                + "\"endereco\":\"Endereco Agenda Varredura\",\"observacao\":\"Obs Varredura\"}"))).isEqualTo(201);
        // sincronização (cliente criado pela fila)
        UUID idLocal = UUID.randomUUID();
        String operacao = "{\"chave\":\"" + UUID.randomUUID() + "\",\"tipo\":\"CRIAR_CLIENTE\",\"idLocal\":\"" + idLocal
                + "\",\"editadoEm\":\"" + java.time.OffsetDateTime.now().minusMinutes(3) + "\",\"dados\":{\"nome\":"
                + "\"Nome Sincronizado Varredura\",\"telefone\":\"31933332222\"}}";
        assertThat(status(chamarJson(post("/api/sincronizacao/operacoes"), "{\"dispositivoId\":\"" + UUID.randomUUID()
                + "\",\"operacoes\":[" + operacao + "]}"))).isEqualTo(200);

        List<String> existentes = jdbc.queryForList("SELECT table_name || '.' || column_name FROM information_schema.columns"
                + " WHERE table_schema = 'public'", String.class);
        assertThat(existentes).doesNotContainAnyElementsOf(COLUNAS_EM_CLARO);

        List<String> achados = new ArrayList<>();
        List<String> tabelas = jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema ="
                + " 'public' AND table_type = 'BASE TABLE' AND table_name <> 'flyway_schema_history'", String.class);
        for (String tabela : tabelas) {
            for (String linha : jdbc.queryForList("SELECT t::text FROM " + tabela + " t", String.class)) {
                for (String valor : SENTINELAS) {
                    if (linha.contains(valor)) {
                        achados.add(tabela + " contem " + valor.charAt(0) + "...");
                    }
                }
            }
        }
        assertThat(achados).as("tabelas com valor pessoal em claro").isEmpty();
        // os fluxos gravaram de fato (a varredura não passa por estar vazia)
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos", Long.class)).isPositive();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM assinaturas_proposta", Long.class)).isPositive();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM agendamentos", Long.class)).isPositive();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sincronizacao_operacoes", Long.class)).isPositive();
    }
}
