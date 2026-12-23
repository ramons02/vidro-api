package br.com.artevidros.business.orcamentos.calculo;

import br.com.artevidros.core.exceptions.NegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Lista de corte, metros de perfil e valor da esquadria (HU-12), idênticos aos do app. Classe pura, só com BigDecimal. */
public final class CalculoEsquadria {
    private static final BigDecimal CM_POR_METRO = new BigDecimal("100");
    private static final int ESCALA_DIVISAO = 6;
    private static final int ESCALA_METROS = 3;
    private static final int ANGULO_MEIA_ESQUADRIA = 45;
    private static final int ANGULO_RETO = 90;
    private static final int PECAS_POR_PAR = 2;

    private CalculoEsquadria() {}

    /** {@code round1(largura / folhas + trespasse)}, com a divisão em escala 6 (HALF_UP). */
    public static BigDecimal travessa(BigDecimal larguraCm, int folhas, BigDecimal trespasseCm) {
        BigDecimal parte = larguraCm.divide(BigDecimal.valueOf(folhas), ESCALA_DIVISAO, RoundingMode.HALF_UP);
        return Arredondamento.meia1(parte.add(trespasseCm));
    }

    /** {@code round1(altura - desconto)}. */
    public static BigDecimal montante(BigDecimal alturaCm, BigDecimal descontoAlturaCm) {
        return Arredondamento.meia1(alturaCm.subtract(descontoAlturaCm));
    }

    /**
     * Calcula a esquadria para o vão (as medidas são antes arredondadas a 1 casa), a quantidade do item, os
     * parâmetros já resolvidos e o preço por m² do vidro.
     *
     * @throws NegocioException se a altura da folha (altura menos desconto) não for maior que zero
     */
    public static ResultadoEsquadria calcular(BigDecimal larguraCm, BigDecimal alturaCm, int quantidade,
            ParametrosEsquadria p, BigDecimal precoM2Vidro) {
        BigDecimal largura = Arredondamento.meia1(larguraCm);
        BigDecimal altura = Arredondamento.meia1(alturaCm);
        BigDecimal montante = montante(altura, p.descontoAlturaCm());
        if (montante.signum() <= 0) {
            throw new NegocioException("A altura deve ser maior que o desconto da linha ("
                    + p.descontoAlturaCm().stripTrailingZeros().toPlainString().replace('.', ',') + " cm).");
        }
        BigDecimal travessa = travessa(largura, p.folhas(), p.trespasseCm());
        int anguloMarco = p.meiaEsquadria() ? ANGULO_MEIA_ESQUADRIA : ANGULO_RETO;
        int porItem = quantidade * PECAS_POR_PAR;
        int folhas = p.folhas() * porItem;

        List<Corte> cortes = new ArrayList<>();
        cortes.add(new Corte(1, "Marco superior/inferior", "Marco " + p.linhaNome(), porItem, largura, anguloMarco));
        cortes.add(new Corte(2, "Marco lateral", "Marco " + p.linhaNome(), porItem, altura, anguloMarco));
        cortes.add(new Corte(3, "Folha travessa", "Travessa " + p.linhaNome(), folhas, travessa, ANGULO_RETO));
        cortes.add(new Corte(4, "Folha montante", "Montante " + p.linhaNome(), folhas, montante, ANGULO_RETO));

        BigDecimal somaCm = BigDecimal.ZERO;
        for (Corte c : cortes) {
            somaCm = somaCm.add(c.medidaCm().multiply(BigDecimal.valueOf(c.quantidade())));
        }
        BigDecimal metros = somaCm.divide(CM_POR_METRO).setScale(ESCALA_METROS, RoundingMode.HALF_UP);
        BigDecimal valorPerfil = Arredondamento.dinheiro2(metros.multiply(p.precoMetro()));
        ResultadoVidro vidro = CalculoVidro.calcular(largura, altura, quantidade, precoM2Vidro);
        return new ResultadoEsquadria(List.copyOf(cortes), metros, Arredondamento.dinheiro2(metros), valorPerfil,
                vidro.area(), vidro.valor(), vidro.valor().add(valorPerfil));
    }
}
