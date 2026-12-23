package br.com.artevidros.business.guiaobra;

import java.util.List;

/** Textos padrão das etapas da guia (HU-18, FR-004 e FR-005). Fixos no sistema; copiados para o orçamento na criação. */
public final class ModeloGuia {
    public static final List<String> INSTALADOR_ESQUADRIA = List.of(
            "Separar as barras por perfil (marco, travessa, montante) conforme o plano de corte",
            "Cortar o marco em meia esquadria (45° e 45°)",
            "Cortar travessas e montantes das folhas em corte reto (90°)",
            "Montar o marco com cantoneiras e vedar os cantos",
            "Montar as folhas, rodízios, fecho e escovas de vedação",
            "Instalar o vidro com gaxeta e conferir esquadro e prumo",
            "Fixar no vão, vedar com silicone neutro e testar o deslizamento");

    public static final List<String> INSTALADOR_VIDRO = List.of(
            "Separar os vidros e as ferragens conforme o projeto",
            "Conferir as medidas dos vãos na obra",
            "Instalar o vidro e as ferragens",
            "Fixar, vedar com silicone neutro e testar");

    public static final List<String> CLIENTE = List.of(
            "Medidas e acabamento conferem com a proposta",
            "Abertura, fechamento e travas funcionando",
            "Vidros sem trincas ou riscos",
            "Local limpo e entulho retirado",
            "Orientações de uso e garantia recebidas");

    private ModeloGuia() {}

    public static List<String> instalador(boolean comEsquadria) {
        return comEsquadria ? INSTALADOR_ESQUADRIA : INSTALADOR_VIDRO;
    }
}
