package br.com.artevidros.business.linhasaluminio;

import java.util.regex.Pattern;

final class NormalizacaoLinha {
    private static final Pattern ESPACOS = Pattern.compile("\\s+");

    private NormalizacaoLinha() {}

    /** Tira espaços das pontas e deixa um só espaço entre as palavras. */
    static String nome(String valor) {
        return valor == null ? "" : ESPACOS.matcher(valor.trim()).replaceAll(" ");
    }
}
