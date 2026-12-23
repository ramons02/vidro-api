package br.com.artevidros.business.auth;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface IRecuperacaoSenhaRepository extends IGenericRepository<RecuperacaoSenhaModel> {

    RecuperacaoSenhaModel salvar(RecuperacaoSenhaModel pedido);

    /** Invalida os pedidos do usuário que ainda não foram usados. */
    void invalidarPendentes(Long usuarioId);

    /** Quantos pedidos o usuário fez na última hora (usados, invalidados ou não). */
    int contarNaUltimaHora(Long usuarioId);

    /** Pedido ativo, não usado e não vencido para o hash do token. */
    Optional<RecuperacaoSenhaModel> buscarValidoPorHash(String tokenHash, OffsetDateTime agora);

    void marcarUsado(Long id, OffsetDateTime quando);
}
