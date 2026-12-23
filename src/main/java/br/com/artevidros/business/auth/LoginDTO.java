package br.com.artevidros.business.auth;

import java.time.OffsetDateTime;

public record LoginDTO(String tokenAcesso, OffsetDateTime expiraEm, boolean senhaProvisoria, UsuarioResumoDTO usuario) {}
