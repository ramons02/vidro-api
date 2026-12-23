package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import java.util.Optional;

public interface IUsuarioService extends IGenericService<UsuarioListaDTO> {

    /** Cria um administrador com senha provisória; o e-mail é normalizado. */
    UsuarioModel criarAdministrador(String nome, String email, String senhaProvisoria);

    Optional<UsuarioModel> buscarPorEmail(String email);

    Optional<UsuarioModel> buscarModel(Long id);

    /**
     * Troca a senha provisória do usuário pela nova (HU-02). Falha com 400 por campo se alguma regra for violada e com
     * regra de negócio (422) se a conta não estiver aguardando a troca.
     */
    void trocarSenha(Long id, String senhaNova, String confirmacao);

    /**
     * Define a nova senha pela recuperação (HU-03): mesmas regras de composição, sem a regra da provisória. Zera
     * provisória, validade, falhas e bloqueio. Devolve se o usuário existe e está ativo (senão não altera nada).
     */
    boolean redefinirSenha(Long id, String senhaNova, String confirmacao);

    /** Resultado da redefinição pelo administrador: nome do usuário e a senha provisória gerada (mostrada uma vez). */
    record SenhaRedefinida(String nome, SenhaProvisoriaDTO senha) {}

    /** Lista todos os usuários, o logado primeiro e marcado como "voce". */
    List<UsuarioListaDTO> listarParaGestao(Long logadoId);

    UsuarioListaDTO buscarParaGestao(Long logadoId, Long id);

    /** Cria um administrador pelo cadastro do administrador logado (validação por campo, 422 se o e-mail existir). */
    UsuarioListaDTO criar(Long logadoId, UsuarioCriarRequest req);

    /** Gera nova senha provisória para outro usuário, revoga as sessões dele e devolve a senha uma única vez. */
    SenhaRedefinida redefinirSenhaProvisoria(Long logadoId, Long id);

    /** Desativa outro usuário e revoga as sessões dele; idempotente. */
    UsuarioListaDTO desativar(Long logadoId, Long id);

    /** Reativa o usuário e zera o bloqueio por tentativas; idempotente. */
    UsuarioListaDTO reativar(Long logadoId, Long id);

    /** Alterna ativo e desativado, sob as mesmas regras de {@link #desativar} e {@link #reativar}. */
    void alternarSituacao(Long logadoId, Long id);
}
