package br.com.artevidros.core.pdf;

import java.util.ArrayList;
import java.util.List;

/**
 * Dados da empresa que saem no cabeçalho e no rodapé dos PDFs. Campo ausente é omitido: nunca sai "null" nem rótulo sem
 * valor. O nome cai em "Arte Vidros" quando vem vazio.
 */
public record EmpresaPdf(String nome, String cnpj, String telefone, String email, String contatoPrivacidade,
        String siteUrl) {
    public static final String NOME_PADRAO = "Arte Vidros";

    public EmpresaPdf {
        nome = vazio(nome) ? NOME_PADRAO : nome.trim();
        cnpj = vazio(cnpj) ? null : cnpj.trim();
        telefone = vazio(telefone) ? null : telefone.trim();
        email = vazio(email) ? null : email.trim();
        contatoPrivacidade = vazio(contatoPrivacidade) ? null : contatoPrivacidade.trim();
        siteUrl = vazio(siteUrl) ? null : siteUrl.trim().replaceAll("/+$", "");
    }

    /** Sem contato de privacidade nem endereço do site (uso avulso e testes). */
    public EmpresaPdf(String nome, String cnpj, String telefone, String email) {
        this(nome, cnpj, telefone, email, null, null);
    }

    public static EmpresaPdf padrao() {
        return new EmpresaPdf(null, null, null, null, null, null);
    }

    /** "CNPJ 00.000.000/0001-00 | (00) 00000-0000 | contato@x.com", só com o que existir; vazio se nada existir. */
    public String linhaContato() {
        List<String> partes = new ArrayList<>();
        if (cnpj != null) {
            partes.add(Character.isDigit(cnpj.charAt(0)) ? "CNPJ " + cnpj : cnpj);
        }
        if (telefone != null) {
            partes.add(telefone);
        }
        if (email != null) {
            partes.add(email);
        }
        return String.join(" | ", partes);
    }

    /**
     * Canal do titular no aviso de privacidade (HU-35): o contato de privacidade cadastrado; se não houver, o telefone
     * e o e-mail da vidraçaria; nulo se nada existir (a linha some do aviso).
     */
    public String contatoParaPrivacidade() {
        if (contatoPrivacidade != null) {
            return contatoPrivacidade;
        }
        if (telefone != null && email != null) {
            return telefone + " ou " + email;
        }
        return telefone != null ? telefone : email;
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank() || "null".equalsIgnoreCase(s.trim());
    }
}
