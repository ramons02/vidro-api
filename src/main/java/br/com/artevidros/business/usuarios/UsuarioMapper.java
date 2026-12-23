package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.helpers.IGenericMapper;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper implements IGenericMapper<UsuarioModel, UsuarioDTO> {

    @Override
    public UsuarioDTO toDto(UsuarioModel model) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setNome(model.getNome());
        dto.setEmail(model.getEmail());
        dto.setPerfil(model.getPerfil());
        return dto;
    }

    /** O DTO nunca carrega senha; a conversão inversa não é usada. */
    @Override
    public UsuarioModel toEntity(UsuarioDTO dto) {
        throw new UnsupportedOperationException("Usuário é criado por UsuarioService.criarAdministrador");
    }
}
