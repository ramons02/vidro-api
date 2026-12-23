package br.com.artevidros.business.propostas;

/** Normaliza o telefone do cliente para o formato internacional do WhatsApp (HU-13, FR-007). */
public final class TelefoneWhatsapp {
    private TelefoneWhatsapp() {}

    /** Verdadeiro quando não há nenhum dígito para usar. */
    public static boolean semTelefone(String telefone) {
        return telefone == null || telefone.isBlank();
    }

    /**
     * Só dígitos: 10 ou 11 recebem o prefixo 55; 12 ou 13 só valem se já começarem por 55. Devolve nulo para
     * qualquer outro caso.
     */
    public static String normalizar(String telefone) {
        if (telefone == null) {
            return null;
        }
        String digitos = telefone.replaceAll("\\D", "");
        int n = digitos.length();
        if (n == 10 || n == 11) {
            return "55" + digitos;
        }
        if ((n == 12 || n == 13) && digitos.startsWith("55")) {
            return digitos;
        }
        return null;
    }
}
