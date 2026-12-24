package br.com.artevidros.core.helpers;

/** Máscaras de dado pessoal para listas e detalhes (LGPD, HU-32 FR-007). Entradas já normalizadas; nulo continua nulo. */
public final class Mascaras {
    private Mascaras() {}

    /** Telefone só com dígitos: {@code (11) *****-4321}. */
    public static String telefone(String digitos) {
        if (digitos == null || digitos.isEmpty()) {
            return null;
        }
        if (digitos.length() < 10) {
            return "*".repeat(digitos.length());
        }
        String ddd = digitos.substring(0, 2);
        String fim = digitos.substring(digitos.length() - 4);
        return "(" + ddd + ") " + "*".repeat(digitos.length() - 6) + "-" + fim;
    }

    /** E-mail: primeira letra, três asteriscos e o domínio. */
    public static String email(String email) {
        if (email == null || email.isEmpty()) {
            return null;
        }
        int arroba = email.indexOf('@');
        String primeira = email.substring(0, 1);
        return arroba < 1 ? primeira + "***" : primeira + "***" + email.substring(arroba);
    }

    /** CPF {@code ***.456.789-**} e CNPJ {@code **.ABC.345/****-35}; outro tamanho vira só asteriscos. */
    public static String documento(String normalizado) {
        if (normalizado == null || normalizado.isEmpty()) {
            return null;
        }
        if (normalizado.length() == 11) {
            return "***." + normalizado.substring(3, 6) + "." + normalizado.substring(6, 9) + "-**";
        }
        if (normalizado.length() == 14) {
            return "**." + normalizado.substring(2, 5) + "." + normalizado.substring(5, 8) + "/****-"
                    + normalizado.substring(12);
        }
        return "*".repeat(normalizado.length());
    }
}
