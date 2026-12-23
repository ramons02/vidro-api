package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.services.IGenericService;
import java.util.Optional;

public interface IUsuarioService extends IGenericService<UsuarioDTO> {

    /** Cria um administrador com senha provisória; o e-mail é normalizado. */
    UsuarioModel criarAdministrador(String nome, String email, String senhaProvisoria);

    Optional<UsuarioModel> buscarPorEmail(String email);

    Optional<UsuarioModel> buscarModel(Long id);
}
