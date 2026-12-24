package br.com.artevidros.business.orcamentos;

/** Forma de pagamento do orçamento (HU-30). O nome vai na API; o rótulo, na proposta. */
public enum FormaPagamento {
    PIX("Pix"),
    DINHEIRO("Dinheiro"),
    CARTAO_DEBITO("Cartão de débito"),
    CARTAO_CREDITO("Cartão de crédito"),
    BOLETO("Boleto"),
    TRANSFERENCIA("Transferência");

    private final String rotulo;

    FormaPagamento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Valor da API (aceita minúsculas); nulo se não for uma das seis formas. */
    public static FormaPagamento ler(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return valueOf(texto.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
