package br.com.artevidros.business.projetotempera;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Projeto para têmpera como a tela o enxerga. Medidas em cm e áreas em m² trafegam como texto decimal com ponto
 * (por exemplo "47.0"), nunca como número de ponto flutuante.
 */
public record ProjetoTemperaDTO(Long orcamentoId, String numero, String cliente, List<Grupo> grupos,
        String areaTotalM2, int itensForaDaTempera, List<String> avisos, boolean podeEnviar, List<Envio> envios) {

    public record Fornecedor(Long id, String nome, String whatsapp) {}

    public record Grupo(Fornecedor fornecedor, List<Peca> pecas, String areaTotalM2) {}

    public record Peca(Long itemId, String peca, int quantidade, String larguraCm, String alturaCm, Integer espessuraMm,
            String tipoVidro, String lapidacao, int furosQuantidade, String furoDiametroMm, String observacao,
            String areaM2, String erro, String descontoVidroLarguraCm, String descontoVidroAlturaCm) {}

    public record Envio(Long id, String canal, String fornecedor, OffsetDateTime enviadoEm) {}
}
