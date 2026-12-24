package br.com.artevidros.business.clientes;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * CPF e CNPJ (numérico e alfanumérico, IN RFB 2.229/2024). Classe pura; os mesmos vetores de teste valem no app.
 * O CNPJ tem 12 caracteres alfanuméricos e 2 dígitos verificadores; o valor de cada caractere é o código ASCII menos 48.
 */
public final class DocumentoFiscal {
    public static final String CPF = "CPF";
    public static final String CNPJ = "CNPJ";

    private static final Pattern PONTUACAO = Pattern.compile("[.\\-/\\s]");
    private static final Pattern FORMATO_CPF = Pattern.compile("[0-9]{11}");
    private static final Pattern FORMATO_CNPJ = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");
    private static final int[] PESOS_CNPJ = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private DocumentoFiscal() {}

    /** Tira pontuação e espaços e passa para maiúsculas; vazio vira nulo. Não valida. */
    public static String normalizar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpo = PONTUACAO.matcher(valor).replaceAll("").toUpperCase(Locale.ROOT);
        return limpo.isEmpty() ? null : limpo;
    }

    /** {@code CPF}, {@code CNPJ} ou nulo, a partir de um documento já normalizado e válido. */
    public static String tipo(String normalizado) {
        if (normalizado == null) {
            return null;
        }
        if (cpfValido(normalizado)) {
            return CPF;
        }
        return cnpjValido(normalizado) ? CNPJ : null;
    }

    /** Documento normalizado que é CPF ou CNPJ válido. */
    public static boolean valido(String normalizado) {
        return tipo(normalizado) != null;
    }

    public static boolean cpfValido(String d) {
        if (d == null || !FORMATO_CPF.matcher(d).matches() || todosIguais(d)) {
            return false;
        }
        return digitoCpf(d, 9) == d.charAt(9) - '0' && digitoCpf(d, 10) == d.charAt(10) - '0';
    }

    public static boolean cnpjValido(String d) {
        if (d == null || !FORMATO_CNPJ.matcher(d).matches() || todosIguais(d)) {
            return false;
        }
        return digitoCnpj(d, 12) == d.charAt(12) - '0' && digitoCnpj(d, 13) == d.charAt(13) - '0';
    }

    private static int digitoCpf(String d, int quantos) {
        int soma = 0;
        for (int i = 0; i < quantos; i++) {
            soma += (d.charAt(i) - '0') * (quantos + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    private static int digitoCnpj(String d, int quantos) {
        int soma = 0;
        int deslocamento = PESOS_CNPJ.length - quantos;
        for (int i = 0; i < quantos; i++) {
            soma += (d.charAt(i) - 48) * PESOS_CNPJ[i + deslocamento];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(String d) {
        return d.chars().allMatch(c -> c == d.charAt(0));
    }
}
