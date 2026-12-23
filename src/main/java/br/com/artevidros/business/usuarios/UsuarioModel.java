package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioModel extends BaseModel {
    private String nome;
    private String email;
    private String senhaHash;
    private boolean senhaProvisoria;
    private PerfilUsuario perfil = PerfilUsuario.ADMIN;
    private int tentativasFalhas;
    private OffsetDateTime bloqueadoAte;
    private OffsetDateTime senhaProvisoriaExpiraEm;
}
