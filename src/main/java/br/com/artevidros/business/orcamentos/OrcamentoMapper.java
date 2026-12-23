package br.com.artevidros.business.orcamentos;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrcamentoMapper {

    public OrcamentoDTO toDto(OrcamentoModel o, List<OrcamentoItemModel> itens) {
        return new OrcamentoDTO(o.getId(), o.getIdLocal(), o.getNumero(), numeroFormatado(o.getNumero()), o.getClienteId(),
                o.getClienteNome(), o.getDescricao(), o.getStatus(), texto(o.getPercentualInstalacao()), o.getValidadeDias(),
                texto(o.getAreaTotalM2()), texto(o.getValorItens()), texto(o.getValorInstalacao()),
                texto(o.getValorTotal()), o.getVersao(), o.getAtualizadoEm(), o.getCongeladoEm(),
                itens.stream().map(this::toItemDto).toList());
    }

    private OrcamentoDTO.ItemDTO toItemDto(OrcamentoItemModel i) {
        return new OrcamentoDTO.ItemDTO(i.getId(), i.getPosicao(), i.getTipo(), i.getMaterialId(), i.getVidroNome(),
                texto(i.getVidroPrecoM2()), texto(i.getLarguraCm()), texto(i.getAlturaCm()), i.getQuantidade(),
                texto(i.getAreaM2()), texto(i.getValorItem()));
    }

    /** {@code #} mais o número com no mínimo 4 dígitos. */
    public static String numeroFormatado(int numero) {
        return String.format("#%04d", numero);
    }

    private static String texto(BigDecimal v) {
        return v == null ? null : v.toPlainString();
    }
}
