package br.com.artevidros.business.projeto3d.dto;

import java.math.BigDecimal;

/** Item para o desenho 3D: só tipo, tipologia, folhas, cor do perfil, vidro, medidas em cm e quantidade. */
public record ItemProjeto3dDTO(String tipo, String rotulo, Integer folhas, String corPerfil, String vidro,
        BigDecimal larguraCm, BigDecimal alturaCm, int quantidade) {}
