package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.clientes.TipoHistorico;
import br.com.artevidros.business.financeiro.vinculo.HistoricoClienteObras;
import br.com.artevidros.business.financeiro.vinculo.VinculoClienteFinanceiro;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** HU-19 (T046): contratos de vínculo e histórico do cliente (HU-05). */
class VinculoClienteTest extends FinanceiroTesteBase {
    @Autowired
    VinculoClienteFinanceiro vinculo;
    @Autowired
    HistoricoClienteObras historico;

    @Test
    void clienteSemObraNaoEstaEmUso() throws Exception {
        criar(corpoPadrao());
        assertThat(vinculo.possuiVinculo(clienteId)).isFalse();
        assertThat(historico.itens(clienteId)).isEmpty();
        assertThat(vinculo.possuiVinculo(clienteId + 1000)).isFalse();
    }

    @Test
    void clienteComObraOuLancamentoEstaEmUsoEOHistoricoListaAsObras() throws Exception {
        long a = obra("3150.00");
        assertThat(vinculo.possuiVinculo(clienteId)).isTrue();
        lancar(a, "RECEITA", hoje().toString(), "100.00");
        assertThat(vinculo.possuiVinculo(clienteId)).isTrue();
        List<HistoricoItemDTO> itens = historico.itens(clienteId);
        assertThat(itens).hasSize(1);
        assertThat(itens.get(0).tipo()).isEqualTo(TipoHistorico.OBRA);
        assertThat(itens.get(0).id()).isEqualTo(a);
        assertThat(itens.get(0).valor()).isEqualByComparingTo(new BigDecimal("3150.00"));
        assertThat(itens.get(0).situacao()).isEqualTo("Em andamento");
        jdbc.update("INSERT INTO entregas_obra (orcamento_id, assinatura_png, usuario_id) VALUES (?, ?, ?)", a,
                new byte[] {1}, usuarioId());
        assertThat(historico.itens(clienteId).get(0).situacao()).isEqualTo("Concluída");
    }
}
