package br.com.artevidros.business.orcamentos;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Orçamento como a tela o enxerga. Decimais saem como texto com ponto (por exemplo "2548.86"). */
public record OrcamentoDTO(Long id, UUID idLocal, int numero, String numeroFormatado, Long clienteId,
        String clienteNome, String descricao, StatusOrcamento status, String percentualInstalacao, int validadeDias,
        String areaTotalM2, String valorItens, String valorInstalacao, String valorTotal, int versao,
        OffsetDateTime atualizadoEm, OffsetDateTime congeladoEm, OffsetDateTime enviadoEm,
        java.time.LocalDate validoAte, String desconto, FormaPagamento formaPagamento, java.time.LocalDate dataConclusao,
        boolean solicitarNf, List<ItemDTO> itens) {

    /** {@code esquadria} é nulo para item de vidro. */
    public record ItemDTO(Long id, int posicao, TipoItemOrcamento tipo, Long materialId, String vidroNome,
            String vidroPrecoM2, String larguraCm, String alturaCm, int quantidade, String areaM2, String valorVidro,
            String valorItem, EsquadriaDTO esquadria, String produto, String modeloPeca, Integer folhas,
            String corFerragem) {}

    public record EsquadriaDTO(Long tipologiaId, String tipologiaNome, Long linhaId, String linhaNome, Long corId,
            String corNome, int numFolhas, boolean marcoMeiaEsquadria, String precoMetro, String trespasseCm,
            String descontoAlturaCm, String perfilTotalM, String valorPerfil, List<CorteDTO> cortes) {}

    public record CorteDTO(int ordem, String peca, String perfil, int quantidade, String medidaCm, int anguloGraus) {}
}
