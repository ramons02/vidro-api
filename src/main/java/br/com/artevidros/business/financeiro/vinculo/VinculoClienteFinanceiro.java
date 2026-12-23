package br.com.artevidros.business.financeiro.vinculo;

import br.com.artevidros.business.clientes.VinculoClienteVerificador;
import br.com.artevidros.business.financeiro.IObraFinanceiraRepository;
import org.springframework.stereotype.Component;

/** Cliente com obra ou com lançamento financeiro está em uso e não pode ser removido (HU-05). */
@Component
public class VinculoClienteFinanceiro implements VinculoClienteVerificador {
    private final IObraFinanceiraRepository repository;

    public VinculoClienteFinanceiro(IObraFinanceiraRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean possuiVinculo(long clienteId) {
        return repository.clientePossuiObra(clienteId);
    }
}
