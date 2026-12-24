package br.com.artevidros.business.financeiro;

import br.com.artevidros.business.clientes.HistoricoItemDTO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Consulta das obras do financeiro: orçamentos Aprovados, com a situação lida de {@code entregas_obra} (HU-18). */
public interface IObraFinanceiraRepository {

    /** Obra de leitura: o orçamento Aprovado e a situação por entrega assinada. */
    record ObraFinanceira(long orcamentoId, int numero, String cliente, String descricao, BigDecimal valorTotal,
            boolean concluida) {}

    List<ObraFinanceira> listar();

    /** Só devolve orçamento ativo e Aprovado; {@code travar} bloqueia a linha até o fim da transação. */
    Optional<ObraFinanceira> buscarAprovada(long orcamentoId, boolean travar);

    boolean clientePossuiObra(long clienteId);

    List<HistoricoItemDTO> historicoDoCliente(long clienteId);
}
