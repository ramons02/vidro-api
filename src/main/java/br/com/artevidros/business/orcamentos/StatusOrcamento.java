package br.com.artevidros.business.orcamentos;

public enum StatusOrcamento {
    RASCUNHO("Rascunho"),
    ENVIADO("Enviado"),
    APROVADO("Aprovado"),
    RECUSADO("Recusado");

    private final String rotulo;

    StatusOrcamento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
