package br.com.artevidros.business.financeiro;

import org.springframework.stereotype.Component;

@Component
public class LancamentoFinanceiroMapper {

    public LancamentoFinanceiroDTO toDto(LancamentoFinanceiroModel m) {
        LancamentoFinanceiroDTO d = new LancamentoFinanceiroDTO();
        d.setId(m.getId());
        d.setAtivo(m.isAtivo());
        d.setOrcamentoId(m.getOrcamentoId());
        d.setTipo(m.getTipo());
        d.setSituacao(m.getSituacao());
        d.setDataLancamento(m.getDataLancamento());
        d.setVencimento(m.getVencimento());
        d.setValor(ResumoFinanceiroCalculator.escala2(m.getValor()).toPlainString());
        d.setDescricao(m.getDescricao());
        return d;
    }

    public LancamentoFinanceiroModel toModel(LancamentoRequest req, Long usuarioId) {
        LancamentoFinanceiroModel m = new LancamentoFinanceiroModel();
        m.setUsuarioId(usuarioId);
        aplicar(m, req);
        return m;
    }

    /** Aplica o corpo ao modelo; na edição, um vencimento ausente preserva o original (receber uma parcela). */
    public void aplicar(LancamentoFinanceiroModel m, LancamentoRequest req) {
        m.setOrcamentoId(req.orcamentoId());
        m.setTipo(LancamentoFinanceiroValidation.tipo(req.tipo()));
        m.setSituacao(LancamentoFinanceiroValidation.situacao(req.situacao()));
        m.setValor(new java.math.BigDecimal(req.valor().trim()).setScale(2, java.math.RoundingMode.UNNECESSARY));
        m.setDescricao(req.descricao() == null || req.descricao().isBlank() ? null : req.descricao().trim());
        if (req.vencimento() != null) {
            m.setVencimento(req.vencimento());
        }
        m.setDataLancamento(m.getSituacao() == SituacaoLancamento.PREVISTO ? null : req.dataLancamento());
    }
}
