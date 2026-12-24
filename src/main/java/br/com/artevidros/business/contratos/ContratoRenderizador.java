package br.com.artevidros.business.contratos;

import br.com.artevidros.business.propostas.FormatoProposta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Substitui os campos entre chaves duplas do modelo de contrato (HU-27). Função pura: sem banco, sem relógio e sem
 * registro de texto. A lista de campos é fechada.
 */
public final class ContratoRenderizador {
    public static final List<String> CAMPOS = List.of("contratada", "contratante", "objeto", "valor", "entrada",
            "restante", "entrada_percentual", "prazo_dias_uteis", "garantia_meses", "numero_orcamento", "data");

    private static final Pattern MARCADOR = Pattern.compile("\\{\\{([^{}]*)}}");

    private ContratoRenderizador() {}

    /** Troca cada campo conhecido pelo valor; campos ausentes do mapa ficam vazios. Valores não deixam {@code {{}. */
    public static String renderizar(String texto, Map<String, String> valores) {
        Matcher m = MARCADOR.matcher(texto);
        StringBuilder saida = new StringBuilder();
        while (m.find()) {
            String campo = m.group(1).trim();
            String valor = CAMPOS.contains(campo) ? valores.getOrDefault(campo, "") : "";
            m.appendReplacement(saida, Matcher.quoteReplacement(neutralizar(valor)));
        }
        m.appendTail(saida);
        return saida.toString();
    }

    /** Campos usados no texto que não estão na lista; marcador aberto sem fechar conta como desconhecido. */
    public static List<String> camposDesconhecidos(String texto) {
        List<String> desconhecidos = new ArrayList<>();
        Matcher m = MARCADOR.matcher(texto);
        StringBuilder resto = new StringBuilder();
        while (m.find()) {
            String campo = m.group(1).trim();
            if (!CAMPOS.contains(campo)) {
                desconhecidos.add(campo);
            }
            m.appendReplacement(resto, "");
        }
        m.appendTail(resto);
        if (resto.indexOf("{{") >= 0 || resto.indexOf("}}") >= 0) {
            desconhecidos.add(resto.indexOf("{{") >= 0 ? trechoAberto(resto.toString()) : "}}");
        }
        return desconhecidos;
    }

    public static String moeda(BigDecimal valor) {
        return FormatoProposta.moeda(valor);
    }

    public static String data(LocalDate data) {
        return FormatoProposta.data(data);
    }

    public static String percentual(BigDecimal valor) {
        return FormatoProposta.percentual(valor);
    }

    private static String trechoAberto(String resto) {
        String depois = resto.substring(resto.indexOf("{{") + 2);
        int fim = depois.indexOf('\n');
        String campo = (fim < 0 ? depois : depois.substring(0, fim)).trim();
        return campo.length() > 40 ? campo.substring(0, 40) : campo;
    }

    private static String neutralizar(String valor) {
        return valor.replace("{{", "{ {").replace("}}", "} }");
    }
}
