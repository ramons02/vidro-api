package br.com.artevidros.business.materiais;

import br.com.artevidros.core.helpers.IGenericMapper;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

@Component
public class MaterialMapper implements IGenericMapper<MaterialModel, MaterialDTO> {

    @Override
    public MaterialDTO toDto(MaterialModel model) {
        return toDto(model, false);
    }

    public MaterialDTO toDto(MaterialModel model, boolean emUso) {
        MaterialDTO dto = new MaterialDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setNome(model.getNome());
        dto.setCategoria(model.getCategoria());
        dto.setUnidade(model.getUnidade());
        dto.setPreco(model.getPreco().setScale(2).toPlainString());
        dto.setPrecoAtualizadoEm(model.getPrecoAtualizadoEm());
        dto.setEmUso(emUso);
        dto.setEspessuraMm(model.getEspessuraMm());
        dto.setTemperado(model.isTemperado());
        dto.setFornecedorId(model.getFornecedorId());
        dto.setFornecedorNome(model.getFornecedorNome());
        dto.setFornecedorAtivo(model.getFornecedorAtivo());
        return dto;
    }

    /** Monta o modelo normalizado a partir do pedido já validado. */
    public MaterialModel toModel(MaterialRequest req) {
        MaterialModel m = new MaterialModel();
        aplicar(m, req);
        m.setPrecoAtualizadoEm(OffsetDateTime.now());
        return m;
    }

    /** Copia os campos do pedido para o modelo, normalizando. */
    public void aplicar(MaterialModel m, MaterialRequest req) {
        m.setNome(NormalizacaoMaterial.nome(req.nome()));
        m.setNomeBusca(NormalizacaoMaterial.paraBusca(req.nome()));
        m.setCategoria(MaterialValidation.categoria(req.categoria()));
        m.setUnidade(MaterialValidation.unidade(req.unidade()));
        m.setPreco(MaterialValidation.lerPreco(req.preco()));
        m.setEspessuraMm(req.espessuraMm());
        m.setTemperado(Boolean.TRUE.equals(req.temperado()));
        m.setFornecedorId(req.fornecedorId());
    }

    @Override
    public MaterialModel toEntity(MaterialDTO dto) {
        throw new UnsupportedOperationException("Material é montado a partir de MaterialRequest");
    }
}
