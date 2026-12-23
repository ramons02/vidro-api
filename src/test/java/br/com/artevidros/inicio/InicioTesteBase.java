package br.com.artevidros.inicio;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.agendamentos.AgendamentoTesteBase;
import java.math.BigDecimal;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Base dos testes da tela Início (HU-23): relógio fixo em 23/12/2026, 10:00, e criação direta de orçamentos. */
public abstract class InicioTesteBase extends AgendamentoTesteBase {

    protected JsonNode inicio() throws Exception {
        return corpo(chamar(get("/api/inicio"))).get("dados");
    }

    protected JsonNode indicadores() throws Exception {
        return inicio().get("indicadores");
    }

    protected long usuarioId() {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, DONO);
    }

    /** Insere um orçamento sem passar pelo fluxo; {@code decididoEm} só vale para Aprovado e Recusado (texto com fuso). */
    protected long orc(String status, String valor, String decididoEm, String atualizadoEm) {
        boolean decidido = status.equals("APROVADO") || status.equals("RECUSADO");
        boolean congelado = !status.equals("RASCUNHO");
        return jdbc.queryForObject("INSERT INTO orcamentos (id_local, cliente_id, descricao, status, valor_total, decidido_em,"
                + " decidido_por, congelado_em, enviado_em, valido_ate, atualizado_em) VALUES (?, ?, ?, ?, ?::numeric, ?::timestamptz, ?,"
                + " CASE WHEN ? THEN now() END, CASE WHEN ? THEN now() END, CASE WHEN ? THEN current_date + 15 END, COALESCE(?::timestamptz, now())) RETURNING id", Long.class, UUID.randomUUID(),
                clienteId, "Obra " + status, status, valor, decidido ? decididoEm : null, decidido ? usuarioId() : null,
                congelado, congelado, congelado, atualizadoEm);
    }

    protected long aprovadoEm(String valor, String decididoEm) {
        return orc("APROVADO", valor, decididoEm, null);
    }

    protected static BigDecimal dec(JsonNode n) {
        return new BigDecimal(n.asString());
    }
}
