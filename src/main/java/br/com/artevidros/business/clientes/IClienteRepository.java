package br.com.artevidros.business.clientes;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IClienteRepository extends IGenericRepository<ClienteModel> {

    /**
     * Lista ordenada pelo nome sem acento. {@code termoNome} e {@code digitos} (ambos opcionais) são aplicados com OU.
     */
    /** {@code indiceDocumento} é o índice cego do documento digitado na busca (nulo se não for um documento válido). */
    List<ClienteModel> buscar(String termoNome, String digitos, String indiceDocumento, boolean incluirDesativados);

    Optional<ClienteModel> buscarPorIdLocal(UUID idLocal);

    void definirAtivo(Long id, boolean ativo);

    /** Apaga a linha de fato (remoção definitiva). */
    void apagar(Long id);
}
