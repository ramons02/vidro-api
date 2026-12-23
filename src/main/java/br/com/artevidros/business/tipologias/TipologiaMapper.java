package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.helpers.IGenericMapper;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class TipologiaMapper implements IGenericMapper<TipologiaModel, TipologiaDTO> {

    @Override
    public TipologiaDTO toDto(TipologiaModel model) {
        TipologiaDTO dto = new TipologiaDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setNome(model.getNome());
        dto.setCategoria(model.getCategoria());
        dto.setFolhas(model.getFolhas());
        dto.setModelo(model.getModelo());
        dto.setPropria(model.isPropria());
        dto.setLinhaAluminioId(model.getLinhaAluminioId());
        dto.setLinhaAluminioNome(model.getLinhaAluminioNome());
        dto.setTrespasseCm(medida(model.getTrespasseCm()));
        dto.setDescontoAlturaCm(medida(model.getDescontoAlturaCm()));
        dto.setMeiaEsquadria(model.getMeiaEsquadria());
        dto.setDataHoraCriacao(model.getDataHoraCriacao());
        return dto;
    }

    private static String medida(BigDecimal valor) {
        return valor == null ? null : valor.setScale(1).toPlainString();
    }

    @Override
    public TipologiaModel toEntity(TipologiaDTO dto) {
        throw new UnsupportedOperationException("Tipologia é montada a partir do pedido de cadastro");
    }
}
