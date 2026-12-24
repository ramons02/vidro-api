package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** HU-32 (D6, V34_3): só as colunas de dado pessoal podem mudar na assinatura imutável; o resto e o DELETE seguem barrados. */
class GatilhoAssinaturaTest extends AssinaturaTesteBase {
    private static final String BARRADA = "não pode ser alterada nem excluída";

    @Test
    void colunasDeDadoPessoalPodemMudar() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        jdbc.update("UPDATE assinaturas_proposta SET assinado_por_cif = 'x', ip_cif = 'y', aparelho_cif = 'z',"
                + " imagem_cif = 'w', assinado_por = NULL, ip = NULL, aparelho = NULL, imagem_png = NULL"
                + " WHERE orcamento_id = ?", id);
        assertThat(jdbc.queryForObject("SELECT assinado_por_cif FROM assinaturas_proposta WHERE orcamento_id = ?",
                String.class, id)).isEqualTo("x");
    }

    @Test
    void demaisColunasEDeleteContinuamBarrados() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        for (String coluna : new String[] {"documento_hash = repeat('c', 64)", "imagem_sha256 = repeat('d', 64)",
                "assinado_em = now() + interval '1 day'", "codigo_verificacao = 'ZZZZZZZZZZZZZZZZ'",
                "orcamento_id = orcamento_id + 1000", "assinado_por_cif = 'x', documento_hash = repeat('c', 64)"}) {
            assertThatThrownBy(() -> jdbc.update("UPDATE assinaturas_proposta SET " + coluna + " WHERE orcamento_id = ?", id))
                    .as(coluna).hasMessageContaining(BARRADA);
        }
        assertThatThrownBy(() -> jdbc.update("DELETE FROM assinaturas_proposta WHERE orcamento_id = ?", id))
                .hasMessageContaining(BARRADA);
        assertThat(totalAssinaturas(id)).isEqualTo(1);
    }
}
