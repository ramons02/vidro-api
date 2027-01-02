package br.com.artevidros.business.projeto3d.dto;

import java.math.BigDecimal;

/**
 * Item para o desenho 3D: só tipo, tipologia, folhas, cor do perfil, vidro, medidas em cm, quantidade e, para a maquete
 * (HU-33), o modelo e a categoria da tipologia. Nulos em item de vidro. Nenhum dado pessoal nem valor.
 */
public record ItemProjeto3dDTO(String tipo, String rotulo, Integer folhas, String corPerfil, String vidro,
        BigDecimal larguraCm, BigDecimal alturaCm, int quantidade, String modelo, String categoria,
        String modeloPeca, String corFerragem) {}
