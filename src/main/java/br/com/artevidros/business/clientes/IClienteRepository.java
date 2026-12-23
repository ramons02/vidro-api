package br.com.artevidros.business.clientes;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IClienteRepository extends IGenericRepository<ClienteModel> {

    /**
     * Lista ordenada pelo nome sem acento. {@code termoNome} e {@code digitos} (ambos opcionais) são aplicados com OU.
     */
    List<ClienteModel> buscar(String termoNome, String digitos, boolean incluirDesativados);

    Optional<ClienteModel> buscarPorIdLocal(UUID idLocal);

    void definirAtivo(Long id, boolean ativo);

    /** Apaga a linha de fato (remoção definitiva). */
    void apagar(Long id);
}
