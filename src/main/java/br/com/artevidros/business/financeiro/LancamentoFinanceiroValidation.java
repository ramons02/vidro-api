package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.validations.GenericValidation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class LancamentoFinanceiroValidation extends GenericValidation<LancamentoFinanceiroModel>
        implements ILancamentoFinanceiroValidation {
    static final String MSG_OBRA = "Informe a obra.";
    static final String MSG_VALOR = "Informe um valor válido, com até 2 casas decimais.";
    static final String MSG_TIPO = "Informe se é receita ou despesa.";
    static final String MSG_SITUACAO = "Informe se o lançamento é previsto ou realizado.";
    static final String MSG_DATA = "Informe a data do lançamento.";
    static final String MSG_DESCRICAO = "A descrição deve ter até 120 caracteres.";
    static final String MSG_DATA_FUTURA = "A data não pode ser futura. Use uma parcela prevista.";
    static final String MSG_PREVISTO = "Parcela prevista exige vencimento e só vale para receita.";
    static final BigDecimal VALOR_MAXIMO = new BigDecimal("99999999.99");
    private static final int DESCRICAO_MAXIMA = 120;

    /** Tipo informado ou nulo quando ausente ou desconhecido. */
    static TipoLancamento tipo(String texto) {
        return enumDe(TipoLancamento.class, texto);
    }

    /** Situação informada; ausente vale realizado; nula quando desconhecida. */
    static SituacaoLancamento situacao(String texto) {
        return texto == null || texto.isBlank() ? SituacaoLancamento.REALIZADO : enumDe(SituacaoLancamento.class, texto);
    }

    private static <E extends Enum<E>> E enumDe(Class<E> tipo, String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Valor decimal com ponto, maior que zero, até 99.999.999,99 e no máximo 2 casas; nulo quando inválido. */
    static BigDecimal valor(String texto) {
        if (texto == null || !texto.trim().matches("-?\\d{1,15}(\\.\\d{1,6})?")) {
            return null;
        }
        BigDecimal v = new BigDecimal(texto.trim());
        return v.signum() <= 0 || v.scale() > 2 || v.compareTo(VALOR_MAXIMO) > 0 ? null : v;
    }

    @Override
    public List<ErroCampo> validarRequest(LancamentoRequest req) {
        List<ErroCampo> erros = new ArrayList<>();
        if (req == null) {
            erros.add(new ErroCampo("orcamentoId", MSG_OBRA));
            return erros;
        }
        if (req.orcamentoId() == null) {
            erros.add(new ErroCampo("orcamentoId", MSG_OBRA));
        }
        if (tipo(req.tipo()) == null) {
            erros.add(new ErroCampo("tipo", MSG_TIPO));
        }
        SituacaoLancamento situacao = situacao(req.situacao());
        if (situacao == null) {
            erros.add(new ErroCampo("situacao", MSG_SITUACAO));
        }
        if (valor(req.valor()) == null) {
            erros.add(new ErroCampo("valor", MSG_VALOR));
        }
        if (situacao == SituacaoLancamento.REALIZADO && req.dataLancamento() == null) {
            erros.add(new ErroCampo("dataLancamento", MSG_DATA));
        }
        if (req.descricao() != null && req.descricao().trim().length() > DESCRICAO_MAXIMA) {
            erros.add(new ErroCampo("descricao", MSG_DESCRICAO));
        }
        return erros;
    }

    @Override
    public void validar(LancamentoFinanceiroModel m) {
        validar(m, DataEmpresa.hoje());
    }

    @Override
    public void validar(LancamentoFinanceiroModel m, LocalDate hoje) {
        if (m.getSituacao() == SituacaoLancamento.PREVISTO) {
            if (m.getTipo() != TipoLancamento.RECEITA || m.getVencimento() == null) {
                throw new NegocioException(MSG_PREVISTO);
            }
            return;
        }
        if (m.getDataLancamento().isAfter(hoje)) {
            throw new NegocioException(MSG_DATA_FUTURA);
        }
    }
}
