package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** HU-36 (T015): a fila de sincronização aceita itens com e sem produto. FR-009. */
class ProdutoNaFilaTest extends SincronizacaoTesteBase {

    private long criarPelaFilaCom(String item) throws Exception {
        String dados = corpoOrcamento(clienteId, "Janela", null, item);
        return enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-1), null, dados)).get("orcamentoId").asLong();
    }

    private String modeloGravado(long orcamentoId) {
        return jdbc.queryForObject("SELECT modelo_peca FROM orcamento_itens WHERE orcamento_id = ? AND ativo", String.class,
                orcamentoId);
    }

    @Test
    void comProduto() throws Exception {
        String item = umItem().replace("}", ",\"produto\":\"BOX\",\"modeloPeca\":\"box-canto\",\"folhas\":3}");
        assertThat(modeloGravado(criarPelaFilaCom(item))).isEqualTo("box-canto");
    }

    @Test
    void semProduto() throws Exception {
        assertThat(modeloGravado(criarPelaFilaCom(umItem()))).isNull();
    }
}
