package br.com.artevidros.business.orcamentos.vinculo;

import br.com.artevidros.business.clientes.VinculoClienteVerificador;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import org.springframework.stereotype.Component;

/** Cliente com orçamento não pode ser removido (HU-05). */
@Component
public class VinculoClienteOrcamentos implements VinculoClienteVerificador {
    private final IOrcamentoRepository repository;

    public VinculoClienteOrcamentos(IOrcamentoRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean possuiVinculo(long clienteId) {
        return repository.existePorCliente(clienteId);
    }
}
