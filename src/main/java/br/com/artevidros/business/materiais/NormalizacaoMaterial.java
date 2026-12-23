package br.com.artevidros.business.materiais;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Normalização do nome do material, aplicada antes de validar e gravar. */
public final class NormalizacaoMaterial {
    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACOS = Pattern.compile("\\s+");

    private NormalizacaoMaterial() {}

    /** Tira espaços das pontas e deixa um só espaço entre as palavras. */
    public static String nome(String valor) {
        return valor == null ? "" : ESPACOS.matcher(valor.trim()).replaceAll(" ");
    }

    /** Minúsculas e sem acento, usado em {@code nome_busca} (nome único) e no termo digitado. */
    public static String paraBusca(String valor) {
        return MARCAS.matcher(Normalizer.normalize(nome(valor), Normalizer.Form.NFD)).replaceAll("")
                .toLowerCase(Locale.ROOT);
    }
}
