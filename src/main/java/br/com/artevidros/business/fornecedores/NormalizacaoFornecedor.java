package br.com.artevidros.business.fornecedores;

import java.util.regex.Pattern;

/** Normalização dos textos do fornecedor, aplicada antes de validar e gravar. */
public final class NormalizacaoFornecedor {
    private static final Pattern ESPACOS = Pattern.compile("\\s+");
    private static final Pattern NAO_DIGITOS = Pattern.compile("\\D");

    private NormalizacaoFornecedor() {}

    /** Tira espaços das pontas e deixa um só espaço entre as palavras. */
    public static String nome(String valor) {
        return valor == null ? "" : ESPACOS.matcher(valor.trim()).replaceAll(" ");
    }

    /** Texto opcional: vazio vira nulo. */
    public static String textoOpcional(String valor) {
        String n = nome(valor);
        return n.isEmpty() ? null : n;
    }

    /** Só os dígitos; vazio vira nulo. */
    public static String digitos(String valor) {
        if (valor == null) {
            return null;
        }
        String d = NAO_DIGITOS.matcher(valor).replaceAll("");
        return d.isEmpty() ? null : d;
    }

    /** "(31) 90000-0000" ou "(31) 3333-4444"; devolve o valor como está se não tiver 10 ou 11 dígitos. */
    public static String formatar(String digitos) {
        if (digitos == null || !digitos.matches("\\d{10,11}")) {
            return digitos;
        }
        int corte = digitos.length() - 4;
        return "(" + digitos.substring(0, 2) + ") " + digitos.substring(2, corte) + "-" + digitos.substring(corte);
    }
}
