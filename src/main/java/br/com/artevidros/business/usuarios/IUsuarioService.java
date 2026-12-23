package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.services.IGenericService;
import java.util.Optional;

public interface IUsuarioService extends IGenericService<UsuarioDTO> {

    /** Cria um administrador com senha provisória; o e-mail é normalizado. */
    UsuarioModel criarAdministrador(String nome, String email, String senhaProvisoria);

    Optional<UsuarioModel> buscarPorEmail(String email);

    Optional<UsuarioModel> buscarModel(Long id);

    /**
     * Troca a senha provisória do usuário pela nova (HU-02). Falha com 400 por campo se alguma regra for violada e com
     * regra de negócio (422) se a conta não estiver aguardando a troca.
     */
    void trocarSenha(Long id, String senhaNova, String confirmacao);
}
