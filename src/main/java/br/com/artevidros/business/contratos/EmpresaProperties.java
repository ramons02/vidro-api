package br.com.artevidros.business.contratos;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Dados da contratada (FR-013): o nome e, só se configurado, o documento da empresa. */
@Component
public class EmpresaProperties {
    private final String nome;
    private final String documento;

    public EmpresaProperties(@Value("${empresa.nome:Arte Vidros}") String nome,
            @Value("${empresa.documento:}") String documento) {
        this.nome = nome.trim();
        this.documento = documento == null ? "" : documento.trim();
    }

    public String nome() {
        return nome;
    }

    /** Documento configurado, ou vazio. */
    public String documento() {
        return documento;
    }

    /** Nome e, se houver, o documento: "Arte Vidros, CNPJ 00.000.000/0001-00". */
    public String contratada() {
        return documento.isEmpty() ? nome : nome + ", " + documento;
    }
}
