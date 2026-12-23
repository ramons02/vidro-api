package br.com.artevidros.business.projetotempera;

import br.com.artevidros.business.orcamentos.calculo.Arredondamento;
import br.com.artevidros.business.orcamentos.calculo.CalculoEsquadria;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * Medida do vidro para a têmpera (HU-16). Classe pura, só com {@link BigDecimal}: a folha vem do
 * {@link CalculoEsquadria} da HU-12 e o vidro é a folha menos as folgas de vidro da linha. As medidas têm uma casa
 * (HALF_UP); a área de cada peça é exata e só o total é arredondado (2 casas, HALF_UP).
 */
public final class CalculoVidroService {
    static final String ERRO_FOLGA = "Folga maior que a folha";
    private static final BigDecimal CM2_POR_M2 = new BigDecimal("10000");

    private CalculoVidroService() {}

    /** Resultado de uma linha de peças iguais; {@code areaM2} é exata e zero quando há erro. */
    public record PecaCalculada(int quantidade, BigDecimal larguraCm, BigDecimal alturaCm, BigDecimal areaM2,
            String erro) {}

    /**
     * Vidro de cada folha da esquadria. Largura = {@code round1(vão / folhas + trespasse) - folgaLargura}; altura =
     * {@code round1(vão - descontoAltura) - folgaAltura}; quantidade = folhas x quantidade do item.
     */
    public static PecaCalculada esquadria(BigDecimal vaoLarguraCm, BigDecimal vaoAlturaCm, int quantidadeItem,
            int folhas, BigDecimal trespasseCm, BigDecimal descontoAlturaCm, BigDecimal folgaLarguraCm,
            BigDecimal folgaAlturaCm) {
        BigDecimal vaoL = Arredondamento.meia1(vaoLarguraCm);
        BigDecimal vaoA = Arredondamento.meia1(vaoAlturaCm);
        BigDecimal folhaL = CalculoEsquadria.travessa(vaoL, folhas, trespasseCm);
        BigDecimal folhaA = CalculoEsquadria.montante(vaoA, descontoAlturaCm);
        BigDecimal largura = Arredondamento.meia1(folhaL.subtract(folgaLarguraCm));
        BigDecimal altura = Arredondamento.meia1(folhaA.subtract(folgaAlturaCm));
        return peca(folhas * quantidadeItem, largura, altura);
    }

    /** Vidro avulso: a medida do item e a quantidade do item. */
    public static PecaCalculada avulso(BigDecimal larguraCm, BigDecimal alturaCm, int quantidade) {
        return peca(quantidade, Arredondamento.meia1(larguraCm), Arredondamento.meia1(alturaCm));
    }

    private static PecaCalculada peca(int quantidade, BigDecimal largura, BigDecimal altura) {
        if (largura.signum() <= 0 || altura.signum() <= 0) {
            return new PecaCalculada(quantidade, largura, altura, BigDecimal.ZERO, ERRO_FOLGA);
        }
        BigDecimal area = largura.multiply(altura).multiply(BigDecimal.valueOf(quantidade)).divide(CM2_POR_M2);
        return new PecaCalculada(quantidade, largura, altura, area, null);
    }

    /** Soma das áreas exatas, arredondada a 2 casas (HALF_UP). */
    public static BigDecimal areaTotal(Collection<BigDecimal> areasExatas) {
        BigDecimal soma = BigDecimal.ZERO;
        for (BigDecimal a : areasExatas) {
            soma = soma.add(a);
        }
        return Arredondamento.dinheiro2(soma);
    }

    /** Área de uma peça para exibição: 4 casas (HALF_UP). */
    public static BigDecimal exibirArea(BigDecimal areaExata) {
        return areaExata.setScale(4, RoundingMode.HALF_UP);
    }
}
