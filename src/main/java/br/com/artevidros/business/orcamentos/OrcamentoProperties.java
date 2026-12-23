package br.com.artevidros.business.orcamentos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Padrões de instalação e validade (HU-11). O valor usado fica gravado em cada orçamento. */
@Component
public class OrcamentoProperties {
    private final BigDecimal instalacaoPadraoPercentual;
    private final int validadePadraoDias;

    public OrcamentoProperties(
            @Value("${arte-vidros.orcamento.instalacao-padrao-percentual}") BigDecimal instalacaoPadraoPercentual,
            @Value("${arte-vidros.orcamento.validade-padrao-dias}") int validadePadraoDias) {
        this.instalacaoPadraoPercentual = instalacaoPadraoPercentual.setScale(2, RoundingMode.HALF_UP);
        this.validadePadraoDias = validadePadraoDias;
    }

    public BigDecimal instalacaoPadraoPercentual() {
        return instalacaoPadraoPercentual;
    }

    public int validadePadraoDias() {
        return validadePadraoDias;
    }
}
