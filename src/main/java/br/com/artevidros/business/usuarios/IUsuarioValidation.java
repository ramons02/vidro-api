package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.validations.IGenericValidation;
import java.util.List;

public interface IUsuarioValidation extends IGenericValidation<UsuarioModel> {

    /** Valida os dados de criação de um administrador e devolve um erro por campo inválido. */
    List<ErroCampo> validarNovoAdministrador(String nome, String email, String senhaProvisoria);
}
