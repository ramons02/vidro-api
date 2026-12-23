package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.dtos.BaseDTO;
import lombok.Getter;
import lombok.Setter;

/** Usuário como a tela de gestão o enxerga. Nunca carrega senha, hash, tentativas ou bloqueio. */
@Getter
@Setter
public class UsuarioListaDTO extends BaseDTO {
    private String nome;
    private String email;
    private PerfilUsuario perfil;
    private SituacaoUsuario situacao;
    private boolean provisoriaVencida;
    private boolean voce;
}
