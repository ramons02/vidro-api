package br.com.artevidros.business.financeiro.vinculo;

import br.com.artevidros.business.clientes.HistoricoClienteFonte;
import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.financeiro.IObraFinanceiraRepository;
import java.util.List;
import org.springframework.stereotype.Component;

/** Obras do cliente (orçamentos Aprovados) no histórico (HU-05). */
@Component
public class HistoricoClienteObras implements HistoricoClienteFonte {
    private final IObraFinanceiraRepository repository;

    public HistoricoClienteObras(IObraFinanceiraRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<HistoricoItemDTO> itens(long clienteId) {
        return repository.historicoDoCliente(clienteId);
    }
}
