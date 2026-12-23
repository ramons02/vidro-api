package br.com.artevidros.business.fornecedores;

/** O que o fornecedor fornece (HU-21). */
public enum CategoriaFornecedor {
    VIDRO("Vidro"),
    ALUMINIO("Alumínio"),
    FERRAGEM("Ferragem"),
    ACESSORIO("Acessório");

    private final String rotulo;

    CategoriaFornecedor(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
