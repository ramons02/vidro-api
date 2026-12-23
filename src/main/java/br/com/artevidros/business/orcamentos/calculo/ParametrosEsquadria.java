package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;

/**
 * Parâmetros já resolvidos de uma esquadria: tudo vem do cadastro (tipologia e linha), nada é fixo no código.
 * Classe pura, sem Spring.
 */
public record ParametrosEsquadria(int folhas, boolean meiaEsquadria, String linhaNome, BigDecimal precoMetro,
        BigDecimal trespasseCm, BigDecimal descontoAlturaCm) {

    /**
     * Precedência entre linha e tipologia (HU-12, D3): trespasse e desconto gravados na tipologia (tipologia própria)
     * valem só quando preenchidos e a linha escolhida é a linha da própria tipologia; em qualquer outro caso valem os
     * da linha. Folhas e meia esquadria vêm sempre da tipologia; o preço por metro, sempre da linha.
     */
    public static ParametrosEsquadria resolver(int folhas, boolean meiaEsquadria, long linhaId, String linhaNome,
            BigDecimal precoMetro, BigDecimal trespasseLinha, BigDecimal descontoLinha, Long linhaDaTipologiaId,
            BigDecimal trespasseTipologia, BigDecimal descontoTipologia) {
        boolean usaDaTipologia = trespasseTipologia != null && descontoTipologia != null && linhaDaTipologiaId != null
                && linhaDaTipologiaId == linhaId;
        return new ParametrosEsquadria(folhas, meiaEsquadria, linhaNome, precoMetro,
                usaDaTipologia ? trespasseTipologia : trespasseLinha,
                usaDaTipologia ? descontoTipologia : descontoLinha);
    }
}
