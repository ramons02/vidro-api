package br.com.artevidros.business.privacidade;

import java.util.function.UnaryOperator;

/**
 * Uma coluna do inventário de dados pessoais (HU-32, data-model.md). {@code claro} é a coluna original (nula nas colunas
 * que a HU-30 já criou cifradas); {@code cif} é a que guarda o valor protegido. Quando há índice cego, {@code idx} é a
 * coluna dele, {@code contexto} separa o HMAC e {@code normalizador} prepara o valor antes do índice.
 */
public record CampoProtegido(String tabela, String claro, String cif, Tipo tipo, String idx, String contexto,
        UnaryOperator<String> normalizador) {

    /** Como o valor em claro é lido e comparado. */
    public enum Tipo { TEXTO, BASE64, JSON }

    static CampoProtegido texto(String tabela, String coluna) {
        return new CampoProtegido(tabela, coluna, coluna + "_cif", Tipo.TEXTO, null, null, null);
    }

    static CampoProtegido comIndice(String tabela, String coluna, String idx, String contexto, UnaryOperator<String> norm) {
        return new CampoProtegido(tabela, coluna, coluna + "_cif", Tipo.TEXTO, idx, contexto, norm);
    }

    static CampoProtegido bytes(String tabela, String claro, String cif) {
        return new CampoProtegido(tabela, claro, cif, Tipo.BASE64, null, null, null);
    }

    /** Coluna que a HU-30 já criou cifrada: não tem par em claro. */
    static CampoProtegido soCifrado(String tabela, String coluna) {
        return new CampoProtegido(tabela, null, coluna, Tipo.TEXTO, null, null, null);
    }

    static CampoProtegido soCifradoComIndice(String tabela, String coluna, String idx, String contexto) {
        return new CampoProtegido(tabela, null, coluna, Tipo.TEXTO, idx, contexto, v -> v);
    }

    /** O mesmo campo depois da contração (V34_9): a coluna cifrada passou a ter o nome original e o claro sumiu. */
    CampoProtegido contraido() {
        if (claro == null) {
            return this;
        }
        String nome = tipo == Tipo.BASE64 ? claro.replace("_png", "") : claro;
        return new CampoProtegido(tabela, null, nome, tipo, idx, contexto, normalizador);
    }

    boolean temClaro() {
        return claro != null;
    }

    boolean temIndice() {
        return idx != null;
    }

    String rotulo() {
        return tabela + "." + cif;
    }
}
