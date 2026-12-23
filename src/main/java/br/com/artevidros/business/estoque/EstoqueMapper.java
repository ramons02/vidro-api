package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.helpers.IGenericMapper;
import org.springframework.stereotype.Component;

@Component
public class EstoqueMapper implements IGenericMapper<EstoqueItemModel, EstoqueItemDTO> {

    @Override
    public EstoqueItemDTO toDto(EstoqueItemModel model) {
        EstoqueItemDTO dto = new EstoqueItemDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setMaterialId(model.getMaterialId());
        dto.setNome(model.getNome());
        dto.setUnidade(rotulo(model.getUnidade()));
        dto.setFornecedorNome(model.getFornecedorNome());
        dto.setQuantidade(model.getQuantidade());
        dto.setQuantidadeMinima(model.getQuantidadeMinima());
        dto.setBaixo(EstoqueService.baixo(model.getQuantidade(), model.getQuantidadeMinima()));
        return dto;
    }

    public MovimentoDTO toDto(EstoqueMovimentoModel m) {
        return new MovimentoDTO(m.getId(), m.getTipo(), m.getQuantidade(), m.getSaldoApos(), m.getDataMovimento(),
                m.getObservacao(), m.getDataHoraCriacao());
    }

    /** Unidade como exibida: {@code m²}, {@code un}, {@code kit} e {@code barra}. */
    public static String rotulo(UnidadeMaterial u) {
        return u == UnidadeMaterial.M2 ? "m²" : u.name().toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public EstoqueItemModel toEntity(EstoqueItemDTO dto) {
        throw new UnsupportedOperationException("Item de estoque é montado a partir de EstoqueItemRequest");
    }
}
