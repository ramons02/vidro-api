package br.com.artevidros.business.cores;

import java.util.List;
import java.util.Optional;

public interface ICorAluminioRepository {

    Optional<CorAluminioModel> buscarPorId(long id);

    /** Cores ativas, ordenadas por nome. */
    List<CorAluminioModel> listarAtivas();
}
