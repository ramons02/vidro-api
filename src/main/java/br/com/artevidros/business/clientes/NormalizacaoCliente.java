package br.com.artevidros.business.clientes;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Normalização dos dados do cliente, aplicada antes de validar e gravar. */
public final class NormalizacaoCliente {
    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACOS = Pattern.compile("\\s+");
    private static final Pattern NAO_DIGITO = Pattern.compile("\\D");
    private static final Pattern SO_NUMEROS_E_MASCARA = Pattern.compile("[0-9\\s().+-]+");

    private NormalizacaoCliente() {}

    /** Tira espaços das pontas e deixa um só espaço entre as palavras. */
    public static String nome(String valor) {
        return valor == null ? "" : ESPACOS.matcher(valor.trim()).replaceAll(" ");
    }

    /** Endereço e cidade: espaços das pontas removidos; vazio vira nulo. */
    public static String textoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    /** UF em maiúsculas; vazio vira nulo. */
    public static String uf(String valor) {
        String t = textoOpcional(valor);
        return t == null ? null : t.toUpperCase(Locale.ROOT);
    }

    /** CEP sem ponto, hífen e espaços; vazio vira nulo. Não valida. */
    public static String cep(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpo = valor.replaceAll("[.\\-\\s]", "");
        return limpo.isEmpty() ? null : limpo;
    }

    /** Minúsculas e sem acento, usado no termo digitado e no índice cego do nome. */
    public static String paraBusca(String valor) {
        String semAcento = MARCAS.matcher(Normalizer.normalize(nome(valor), Normalizer.Form.NFD)).replaceAll("");
        return semAcento.toLowerCase(Locale.ROOT);
    }

    /** Só os dígitos da entrada; vazio vira nulo. */
    public static String telefone(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String digitos = NAO_DIGITO.matcher(valor).replaceAll("");
        return digitos.isEmpty() ? null : digitos;
    }

    public static String email(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim().toLowerCase(Locale.ROOT);
    }

    /** Dígitos do termo quando a busca tem só números (e máscara de telefone); senão nulo. */
    public static String digitosDaBusca(String termo) {
        if (termo == null || termo.isBlank() || !SO_NUMEROS_E_MASCARA.matcher(termo.trim()).matches()) {
            return null;
        }
        return telefone(termo);
    }
}
