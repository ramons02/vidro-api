package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.helpers.IGenericMapper;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper implements IGenericMapper<UsuarioModel, UsuarioListaDTO> {
    private final Clock clock;

    public UsuarioMapper(Clock clock) {
        this.clock = clock;
    }

    @Override
    public UsuarioListaDTO toDto(UsuarioModel model) {
        return toDto(model, null);
    }

    /** Converte marcando "voce" quando o usuário é o logado. */
    public UsuarioListaDTO toDto(UsuarioModel model, Long logadoId) {
        UsuarioListaDTO dto = new UsuarioListaDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setNome(model.getNome());
        dto.setEmail(model.getEmail());
        dto.setPerfil(model.getPerfil());
        dto.setSituacao(!model.isAtivo() ? SituacaoUsuario.DESATIVADO
                : model.isSenhaProvisoria() ? SituacaoUsuario.AGUARDANDO_PRIMEIRO_ACESSO : SituacaoUsuario.ATIVO);
        OffsetDateTime expira = model.getSenhaProvisoriaExpiraEm();
        dto.setProvisoriaVencida(model.isSenhaProvisoria() && expira != null && expira.isBefore(OffsetDateTime.now(clock)));
        dto.setVoce(logadoId != null && logadoId.equals(model.getId()));
        return dto;
    }

    /** O DTO nunca carrega senha; a conversão inversa não é usada. */
    @Override
    public UsuarioModel toEntity(UsuarioListaDTO dto) {
        throw new UnsupportedOperationException("Usuário é criado por UsuarioService.criarAdministrador");
    }
}
