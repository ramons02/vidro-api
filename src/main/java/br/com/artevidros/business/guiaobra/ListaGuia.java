package br.com.artevidros.business.guiaobra;

/** As duas listas da guia de obra (HU-18). */
public enum ListaGuia {
    INSTALADOR("Guia do instalador: separação, corte e montagem"),
    CLIENTE("Guia do cliente: conferência da entrega");

    private final String titulo;

    ListaGuia(String titulo) {
        this.titulo = titulo;
    }

    public String getTitulo() {
        return titulo;
    }
}
