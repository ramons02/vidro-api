package br.com.artevidros.business.propostas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de texto da proposta: moeda, data e medidas no padrão brasileiro. */
public final class FormatoProposta {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FormatoProposta() {}

    /** {@code 2915.66} vira {@code R$ 2.915,66}. */
    public static String moeda(BigDecimal valor) {
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        f.setRoundingMode(RoundingMode.HALF_UP);
        return "R$ " + f.format(valor);
    }

    public static String moeda(String valor) {
        return moeda(new BigDecimal(valor));
    }

    public static String data(LocalDate data) {
        return data.format(DATA);
    }

    /** {@code dd/MM/yyyy HH:mm} no fuso de São Paulo. */
    public static String dataHora(java.time.OffsetDateTime momento) {
        return momento.atZoneSameInstant(ValidadeProposta.FUSO).format(DATA_HORA);
    }

    /** Uma casa decimal e vírgula: {@code 120.0} vira {@code 120,0}. */
    public static String medida(BigDecimal cm) {
        return cm.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /** Sem zeros à direita e com vírgula: {@code 15.00} vira {@code 15}. */
    public static String percentual(BigDecimal valor) {
        BigDecimal limpo = valor.stripTrailingZeros();
        if (limpo.scale() < 0) {
            limpo = limpo.setScale(0);
        }
        return limpo.toPlainString().replace('.', ',');
    }
}
