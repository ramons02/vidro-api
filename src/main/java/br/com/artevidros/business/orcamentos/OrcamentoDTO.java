package br.com.artevidros.business.orcamentos;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Orçamento como a tela o enxerga. Decimais saem como texto com ponto (por exemplo "2548.86"). */
public record OrcamentoDTO(Long id, UUID idLocal, int numero, String numeroFormatado, Long clienteId,
        String clienteNome, String descricao, StatusOrcamento status, String percentualInstalacao, int validadeDias,
        String areaTotalM2, String valorItens, String valorInstalacao, String valorTotal, int versao,
        OffsetDateTime atualizadoEm, OffsetDateTime congeladoEm, List<ItemDTO> itens) {

    public record ItemDTO(Long id, int posicao, TipoItemOrcamento tipo, Long materialId, String vidroNome,
            String vidroPrecoM2, String larguraCm, String alturaCm, int quantidade, String areaM2, String valorItem) {}
}
