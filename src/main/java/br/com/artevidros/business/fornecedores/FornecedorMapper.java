package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.helpers.IGenericMapper;
import br.com.artevidros.core.helpers.Mascaras;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class FornecedorMapper implements IGenericMapper<FornecedorModel, FornecedorDTO> {

    @Override
    public FornecedorDTO toDto(FornecedorModel model) {
        FornecedorDTO dto = new FornecedorDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setDataHoraCriacao(model.getDataHoraCriacao());
        dto.setNome(model.getNome());
        dto.setTelefone(model.getTelefone());
        dto.setWhatsapp(model.getWhatsapp());
        dto.setTelefoneFormatado(NormalizacaoFornecedor.formatar(model.getTelefone()));
        dto.setWhatsappFormatado(NormalizacaoFornecedor.formatar(model.getWhatsapp()));
        dto.setCategorias(List.copyOf(model.getCategorias().stream().sorted().toList()));
        dto.setDescricao(model.getDescricao());
        dto.setPrazoMedioDias(model.getPrazoMedioDias());
        dto.setEmUso(model.getUsos() > 0);
        return dto;
    }

    /** Lista: contato mascarado, sem os números completos. */
    public FornecedorDTO lista(FornecedorModel model) {
        FornecedorDTO dto = toDto(model);
        dto.setTelefone(null);
        dto.setWhatsapp(null);
        dto.setTelefoneFormatado(null);
        dto.setWhatsappFormatado(null);
        dto.setTelefoneMascarado(Mascaras.telefone(model.getTelefone()));
        dto.setWhatsappMascarado(Mascaras.telefone(model.getWhatsapp()));
        return dto;
    }

    /** Monta o modelo normalizado a partir do pedido já validado. */
    public FornecedorModel toModel(FornecedorRequest req) {
        FornecedorModel m = new FornecedorModel();
        aplicar(m, req);
        return m;
    }

    /** Copia os campos do pedido para o modelo, normalizando. */
    public void aplicar(FornecedorModel m, FornecedorRequest req) {
        m.setNome(NormalizacaoFornecedor.nome(req.nome()));
        m.setTelefone(NormalizacaoFornecedor.digitos(req.telefone()));
        m.setWhatsapp(NormalizacaoFornecedor.digitos(req.whatsapp()));
        m.setDescricao(NormalizacaoFornecedor.textoOpcional(req.descricao()));
        m.setPrazoMedioDias(req.prazoMedioDias() == null ? 0 : req.prazoMedioDias());
        Set<CategoriaFornecedor> cats = EnumSet.noneOf(CategoriaFornecedor.class);
        if (req.categorias() != null) {
            req.categorias().forEach(c -> cats.add(FornecedorValidation.categoria(c)));
        }
        m.setCategorias(cats);
    }

    @Override
    public FornecedorModel toEntity(FornecedorDTO dto) {
        throw new UnsupportedOperationException("Fornecedor é montado a partir de FornecedorRequest");
    }
}
