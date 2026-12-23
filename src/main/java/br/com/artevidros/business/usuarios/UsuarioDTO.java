package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.dtos.BaseDTO;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioDTO extends BaseDTO {
    private String nome;
    private String email;
    private PerfilUsuario perfil;
}
