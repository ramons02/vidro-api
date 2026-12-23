package br.com.artevidros.business.auth;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface ISessaoRepository extends IGenericRepository<SessaoModel> {

    Optional<SessaoModel> buscarPorHash(String tokenHash);

    void revogar(Long id, OffsetDateTime quando);

    void revogarTodasDoUsuario(Long usuarioId, OffsetDateTime quando);
}
