package br.com.artevidros.business.projetotempera;

/** Acabamento da borda do vidro enviado à beneficiadora. */
public enum Lapidacao {
    RETA("Reta"),
    POLIDA("Polida"),
    BISOTE("Bisotê");

    private final String rotulo;

    Lapidacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Lê o nome exato do valor; nulo se for vazio ou desconhecido. */
    public static Lapidacao ler(String texto) {
        if (texto == null) {
            return null;
        }
        for (Lapidacao l : values()) {
            if (l.name().equals(texto.trim())) {
                return l;
            }
        }
        return null;
    }
}
