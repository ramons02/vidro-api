package br.com.artevidros.business.clientes;

import java.util.List;

/** Contrato para os módulos de orçamentos e obras fornecerem os itens do histórico do cliente. */
public interface HistoricoClienteFonte {

    List<HistoricoItemDTO> itens(long clienteId);
}
