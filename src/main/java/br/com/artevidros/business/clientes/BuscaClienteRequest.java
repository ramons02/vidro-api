package br.com.artevidros.business.clientes;

/** Corpo da busca de clientes (HU-32): o termo digitado é dado pessoal e não vai na URL. */
public record BuscaClienteRequest(String termo, Boolean incluirDesativados) {
    public boolean comDesativados() {
        return Boolean.TRUE.equals(incluirDesativados);
    }
}
