package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.validations.GenericValidation;
import org.springframework.stereotype.Component;

@Component
public class UsuarioValidation extends GenericValidation<UsuarioModel> implements IUsuarioValidation {

    @Override
    public void validar(UsuarioModel usuario) {
        naoVazio(usuario.getNome(), "Nome");
        naoVazio(usuario.getEmail(), "E-mail");
        validarEmail(usuario.getEmail());
        naoVazio(usuario.getSenhaHash(), "Senha");
    }
}
