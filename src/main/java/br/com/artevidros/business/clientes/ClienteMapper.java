package br.com.artevidros.business.clientes;

import br.com.artevidros.core.helpers.IGenericMapper;
import br.com.artevidros.core.helpers.Mascaras;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ClienteMapper implements IGenericMapper<ClienteModel, ClienteDTO> {

    /** Detalhe e retorno de gravação: contato completo e documento mascarado (o completo vem de {@code /documento}). */
    @Override
    public ClienteDTO toDto(ClienteModel model) {
        ClienteDTO dto = resumo(model);
        dto.setTelefone(model.getTelefone());
        dto.setEmail(model.getEmail());
        dto.setEndereco(model.getEndereco());
        dto.setTelefoneMascarado(null);
        dto.setEmailMascarado(null);
        dto.setDocumentoMascarado(Mascaras.documento(model.getDocumento()));
        dto.setNumero(model.getNumero());
        dto.setBairro(model.getBairro());
        dto.setCep(model.getCep());
        return dto;
    }

    /** Lista e busca: contato mascarado, só o tipo do documento, sem endereço, número, bairro nem CEP (LGPD, FR-004, FR-007). */
    public ClienteDTO resumo(ClienteModel model) {
        ClienteDTO dto = new ClienteDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setNome(model.getNome());
        dto.setTelefoneMascarado(Mascaras.telefone(model.getTelefone()));
        dto.setEmailMascarado(Mascaras.email(model.getEmail()));
        dto.setCidade(model.getCidade());
        dto.setIdLocal(model.getIdLocal());
        dto.setTipoDocumento(DocumentoFiscal.tipo(model.getDocumento()));
        dto.setUf(model.getUf());
        return dto;
    }

    /** Monta o modelo normalizado a partir do pedido (a validação do pedido vem antes). */
    public ClienteModel toModel(ClienteRequest req) {
        ClienteModel c = new ClienteModel();
        aplicar(c, req);
        if (req.idLocal() != null && !req.idLocal().isBlank()) {
            c.setIdLocal(UUID.fromString(req.idLocal().trim()));
        }
        return c;
    }

    /** Copia os campos editáveis do pedido para o modelo, normalizando; não mexe em {@code idLocal}. */
    public void aplicar(ClienteModel c, ClienteRequest req) {
        c.setNome(NormalizacaoCliente.nome(req.nome()));
        c.setNomeBusca(NormalizacaoCliente.paraBusca(req.nome()));
        c.setTelefone(NormalizacaoCliente.telefone(req.telefone()));
        c.setEmail(NormalizacaoCliente.email(req.email()));
        c.setEndereco(NormalizacaoCliente.textoOpcional(req.endereco()));
        c.setCidade(NormalizacaoCliente.textoOpcional(req.cidade()));
        // campos fiscais: nulo mantém o gravado, texto vazio apaga
        if (req.documento() != null) {
            c.setDocumento(DocumentoFiscal.normalizar(req.documento()));
        }
        if (req.numero() != null) {
            c.setNumero(NormalizacaoCliente.textoOpcional(req.numero()));
        }
        if (req.bairro() != null) {
            c.setBairro(NormalizacaoCliente.textoOpcional(req.bairro()));
        }
        if (req.uf() != null) {
            c.setUf(NormalizacaoCliente.uf(req.uf()));
        }
        if (req.cep() != null) {
            c.setCep(NormalizacaoCliente.cep(req.cep()));
        }
    }

    @Override
    public ClienteModel toEntity(ClienteDTO dto) {
        throw new UnsupportedOperationException("Cliente é montado a partir de ClienteRequest");
    }
}
