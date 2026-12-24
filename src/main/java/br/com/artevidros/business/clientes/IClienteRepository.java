package br.com.artevidros.business.clientes;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IClienteRepository extends IGenericRepository<ClienteModel> {

    /**
     * Lista ordenada pelo nome sem acento. {@code termoNome} filtra por trecho do nome (sobre o valor decifrado); os
     * índices cegos (da chave atual e da anterior) filtram por igualdade exata de telefone, e-mail e documento. Os
     * filtros se somam com OU; sem nenhum, devolve todos.
     */
    List<ClienteModel> buscar(String termoNome, List<String> indicesTelefone, List<String> indicesEmail,
            List<String> indicesDocumento, boolean incluirDesativados);

    Optional<ClienteModel> buscarPorIdLocal(UUID idLocal);

    /** Contratos, recibos e propostas assinadas de orçamentos do cliente (documentos que a correção não altera). */
    int contarDocumentosEmitidos(Long clienteId);

    void definirAtivo(Long id, boolean ativo);

    /** Apaga a linha de fato (remoção definitiva). */
    void apagar(Long id);
}
