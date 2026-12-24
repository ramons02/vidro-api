package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;
import java.util.List;

/** Totais do orçamento (HU-11), idênticos aos do app. Classe pura, só com {@link BigDecimal}. */
public final class CalculoOrcamento {
    private static final BigDecimal CEM = new BigDecimal("100");

    private CalculoOrcamento() {}

    /** Área (escala 4) e valor já arredondado (escala 2) de um item. */
    public record ItemCalculado(BigDecimal area, BigDecimal valorItem) {}

    /** {@code round2(valorItens x percentual / 100)}. Escala 2. */
    public static BigDecimal instalacao(BigDecimal valorItens, BigDecimal percentual) {
        return Arredondamento.dinheiro2(valorItens.multiply(percentual).divide(CEM));
    }

    /**
     * Soma as áreas e os valores dos itens (já arredondados), calcula a instalação sobre o valor dos itens e soma o
     * total sem novo arredondamento, menos o desconto (se houver).
     */
    public static ResultadoOrcamento calcular(List<ItemCalculado> itens, BigDecimal percentualInstalacao) {
        return calcular(itens, percentualInstalacao, null);
    }

    /** {@code valorItens + valorInstalacao - desconto}, em escala 2; desconto nulo vale zero (HU-30). */
    public static BigDecimal total(BigDecimal valorItens, BigDecimal valorInstalacao, BigDecimal desconto) {
        BigDecimal bruto = valorItens.add(valorInstalacao);
        return desconto == null ? bruto : bruto.subtract(desconto);
    }

    /** Desconto de 0 até {@code valorItens + valorInstalacao}, com no máximo 2 casas (HU-30, FR-007). */
    public static boolean descontoValido(BigDecimal desconto, BigDecimal valorItens, BigDecimal valorInstalacao) {
        return desconto != null && desconto.signum() >= 0 && desconto.scale() <= 2
                && desconto.compareTo(valorItens.add(valorInstalacao)) <= 0;
    }

    public static ResultadoOrcamento calcular(List<ItemCalculado> itens, BigDecimal percentualInstalacao,
            BigDecimal desconto) {
        BigDecimal area = Arredondamento.area4(BigDecimal.ZERO);
        BigDecimal valores = Arredondamento.dinheiro2(BigDecimal.ZERO);
        for (ItemCalculado item : itens) {
            area = area.add(item.area());
            valores = valores.add(item.valorItem());
        }
        BigDecimal instalacao = instalacao(valores, percentualInstalacao);
        return new ResultadoOrcamento(area, Arredondamento.dinheiro2(area), valores, instalacao,
                total(valores, instalacao, desconto));
    }
}
