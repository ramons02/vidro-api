package br.com.artevidros.business.orcamentos.vinculo;

import br.com.artevidros.business.clientes.HistoricoClienteFonte;
import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import java.util.List;
import org.springframework.stereotype.Component;

/** Orçamentos do cliente no histórico (HU-05). */
@Component
public class HistoricoClienteOrcamentos implements HistoricoClienteFonte {
    private final IOrcamentoRepository repository;

    public HistoricoClienteOrcamentos(IOrcamentoRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<HistoricoItemDTO> itens(long clienteId) {
        return repository.historicoDoCliente(clienteId);
    }
}
