package br.com.artevidros.business.fornecedores;

import org.springframework.stereotype.Service;

/**
 * Uso do fornecedor: material ativo vinculado e envios de projeto para têmpera (HU-16). Um módulo futuro que
 * referencie fornecedor (por exemplo, a lista de compras) soma o seu uso aqui.
 */
@Service
public class FornecedorUsoService {
    private final IFornecedorRepository repository;

    public FornecedorUsoService(IFornecedorRepository repository) {
        this.repository = repository;
    }

    public long contar(long fornecedorId) {
        return repository.contarUsos(fornecedorId);
    }

    public boolean emUso(long fornecedorId) {
        return contar(fornecedorId) > 0;
    }
}
