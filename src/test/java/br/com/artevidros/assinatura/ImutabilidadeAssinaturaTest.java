package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** HU-14 (T003): o gatilho bloqueia DELETE e UPDATE fora das colunas de dado pessoal (HU-32, V34_3). FR-010, SC-004. */
class ImutabilidadeAssinaturaTest extends AssinaturaTesteBase {

    @Test
    void updateEDeleteFalham() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        assertThatThrownBy(() -> jdbc.update("UPDATE assinaturas_proposta SET codigo_verificacao = 'ZZZZZZZZZZZZZZZZ' WHERE orcamento_id = ?", id))
                .hasMessageContaining("não pode ser alterada nem excluída");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM assinaturas_proposta WHERE orcamento_id = ?", id))
                .hasMessageContaining("não pode ser alterada nem excluída");
        assertThat(totalAssinaturas(id)).isEqualTo(1);
        assertThat(ler(jdbc.queryForObject("SELECT assinado_por_cif FROM assinaturas_proposta WHERE orcamento_id = ?",
                String.class, id))).isEqualTo("Maria Fernandes");
    }

    @Test
    void umaPorOrcamentoNoBanco() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO assinaturas_proposta (orcamento_id, imagem_cif, imagem_sha256,"
                + " documento_hash, assinado_por_cif, ip_cif, aparelho_cif, codigo_verificacao) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                id, cif("AQ=="), "a".repeat(64), "b".repeat(64), cif("X"), cif("1.1.1.1"), cif("A"), "AAAABBBBCCCCDDDD"))
                .hasMessageContaining("uk_assinaturas_orcamento");
    }
}
