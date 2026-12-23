package br.com.artevidros.business.guiaobra;

/** PNG da assinatura em base64 puro, sem o prefixo data:image/png;base64. Nunca vai para log. */
public record EntregaRequest(String assinaturaPng) {
    @Override
    public String toString() {
        return "EntregaRequest[assinaturaPng=oculta]";
    }
}
