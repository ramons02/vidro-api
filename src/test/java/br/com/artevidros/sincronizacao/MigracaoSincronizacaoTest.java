package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-22 (T003): tabela de operações, coluna {@code editado_em} e registro de remoções. */
class MigracaoSincronizacaoTest extends SincronizacaoTesteBase {

    @Test
    void tabelaDeOperacoesTemAsColunasDoModelo() {
        List<String> colunas = jdbc.queryForList("SELECT column_name FROM information_schema.columns"
                + " WHERE table_name = 'sincronizacao_operacoes'", String.class);
        assertThat(colunas).contains("id", "data_hora_criacao", "ativo", "chave", "dispositivo_id", "tipo", "orcamento_id",
                "resultado", "mensagem", "editado_em", "resposta_cif");
    }

    @Test
    void orcamentosGanhamEditadoEmObrigatorio() {
        String nulo = jdbc.queryForObject("SELECT is_nullable FROM information_schema.columns"
                + " WHERE table_name = 'orcamentos' AND column_name = 'editado_em'", String.class);
        assertThat(nulo).isEqualTo("NO");
    }

    @Test
    void chaveRepetidaEhRecusadaPeloBanco() {
        String sql = "INSERT INTO sincronizacao_operacoes (chave, dispositivo_id, tipo, resultado, editado_em, resposta_cif)"
                + " VALUES (?, ?, 'CRIAR_CLIENTE', 'APLICADA', now(), 'k00000000:e30=')";
        UUID chave = UUID.randomUUID();
        jdbc.update(sql, chave, APARELHO_A);
        assertThatThrownBy(() -> jdbc.update(sql, chave, APARELHO_B)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void tipoEResultadoForaDaListaSaoRecusados() {
        String sql = "INSERT INTO sincronizacao_operacoes (chave, dispositivo_id, tipo, resultado, editado_em, resposta_cif)"
                + " VALUES (?, ?, ?, ?, now(), 'k00000000:e30=')";
        assertThatThrownBy(() -> jdbc.update(sql, UUID.randomUUID(), APARELHO_A, "OUTRO", "APLICADA"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(sql, UUID.randomUUID(), APARELHO_A, "CRIAR_CLIENTE", "TALVEZ"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void remocaoFisicaFicaRegistradaParaAsQuatroEntidades() {
        jdbc.update("DELETE FROM sincronizacao_removidos");
        jdbc.update("DELETE FROM materiais WHERE id = ?", vidroId);
        jdbc.update("DELETE FROM clientes WHERE id = ?", clienteId);
        List<String> entidades = jdbc.queryForList("SELECT entidade FROM sincronizacao_removidos ORDER BY entidade",
                String.class);
        assertThat(entidades).containsExactly("clientes", "materiais");
        long linha = jdbc.queryForObject("INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm, desconto_altura_cm)"
                + " VALUES ('Linha Migracao', 10, 1, 1) RETURNING id", Long.class);
        jdbc.update("DELETE FROM linhas_aluminio WHERE id = ?", linha);
        assertThat(contar("sincronizacao_removidos WHERE entidade = 'linhas'")).isEqualTo(1);
    }
}
