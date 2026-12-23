package br.com.artevidros.business.tipologias;

import java.util.regex.Pattern;

final class NormalizacaoTipologia {
    private static final Pattern ESPACOS = Pattern.compile("\\s+");

    private NormalizacaoTipologia() {}

    /** Tira espaços das pontas e deixa um só espaço entre as palavras. */
    static String nome(String valor) {
        return valor == null ? "" : ESPACOS.matcher(valor.trim()).replaceAll(" ");
    }
}
