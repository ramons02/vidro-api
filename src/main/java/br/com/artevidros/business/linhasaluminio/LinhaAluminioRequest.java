package br.com.artevidros.business.linhasaluminio;

/** Cadastro e edição de linha. Os decimais chegam como texto, com ponto (a vírgula também é aceita). */
public record LinhaAluminioRequest(String nome, String precoMetro, String trespasseCm, String descontoAlturaCm,
        String descontoVidroLarguraCm, String descontoVidroAlturaCm) {

    /** Pedido sem folgas de vidro (ficam nulas). */
    public LinhaAluminioRequest(String nome, String precoMetro, String trespasseCm, String descontoAlturaCm) {
        this(nome, precoMetro, trespasseCm, descontoAlturaCm, null, null);
    }
}
