package br.com.artevidros.business.planocorte;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Valida os parâmetros de corte (HU-17) sem repetir o valor digitado nas mensagens. */
@Component
public class ParametrosProducaoValidation {
    static final BigDecimal BARRA_MAX = new BigDecimal("1200");
    static final BigDecimal SERRA_MAX = BigDecimal.ONE;
    static final String MSG_SERRA = "A perda de serra deve ficar entre 0 e 1 cm.";
    static final String MSG_BARRA = "O comprimento da barra deve ser maior que zero e no máximo 1.200 cm.";
    private static final Pattern NUMERO = Pattern.compile("[0-9]+([.,][0-9]+)?");

    /** Valores já validados, com uma casa decimal. */
    public record Dados(BigDecimal comprimentoBarraCm, BigDecimal perdaSerraCm) {}

    public Dados validar(ParametrosProducaoRequest req) {
        BigDecimal barra = numero(req.comprimentoBarraCm());
        if (barra == null || barra.signum() <= 0 || barra.compareTo(BARRA_MAX) > 0) {
            falhar("comprimentoBarraCm", MSG_BARRA);
        }
        BigDecimal serra = numero(req.perdaSerraCm());
        if (serra == null || serra.compareTo(SERRA_MAX) > 0) {
            falhar("perdaSerraCm", MSG_SERRA);
        }
        return new Dados(barra.setScale(1), serra.setScale(1));
    }

    /** Número positivo com no máximo uma casa decimal; nulo se inválido. */
    private static BigDecimal numero(String texto) {
        if (texto == null || !NUMERO.matcher(texto.trim()).matches()) {
            return null;
        }
        BigDecimal v = new BigDecimal(texto.trim().replace(',', '.'));
        return v.stripTrailingZeros().scale() > 1 ? null : v;
    }

    private static void falhar(String campo, String mensagem) {
        throw new CamposInvalidosException(mensagem, List.of(new ErroCampo(campo, mensagem)));
    }
}
