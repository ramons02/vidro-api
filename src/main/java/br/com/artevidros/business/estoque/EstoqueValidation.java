package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.validations.GenericValidation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class EstoqueValidation extends GenericValidation<EstoqueItemModel> implements IEstoqueValidation {
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    static final int OBSERVACAO_MAX = 200;
    /** NUMERIC(14,3) comporta até 11 dígitos inteiros. */
    private static final BigDecimal LIMITE = new BigDecimal("100000000000");

    static final String MSG_QUANTIDADE = "Informe uma quantidade maior que zero.";
    static final String MSG_QUANTIDADE_LIMITE = "Informe uma quantidade válida.";
    static final String MSG_INTEIRA = "Esta unidade aceita apenas quantidades inteiras.";
    static final String MSG_CASAS = "Use até 3 casas decimais.";
    static final String MSG_MINIMO = "Informe um mínimo válido.";
    static final String MSG_DATA = "A data não pode ser futura.";
    static final String MSG_OBSERVACAO = "A observação deve ter no máximo 200 caracteres.";

    @Override
    public void validar(EstoqueItemModel m) {
        m.setQuantidadeMinima(minimo(m.getQuantidadeMinima(), m.getUnidade()));
    }

    @Override
    public BigDecimal quantidade(BigDecimal valor, UnidadeMaterial unidade) {
        if (valor == null || valor.signum() <= 0) {
            throw erro(MSG_QUANTIDADE);
        }
        if (valor.compareTo(LIMITE) >= 0) {
            throw erro(MSG_QUANTIDADE_LIMITE);
        }
        BigDecimal limpo = valor.stripTrailingZeros();
        if (unidade == UnidadeMaterial.M2) {
            if (limpo.scale() > 3) {
                throw erro(MSG_CASAS);
            }
        } else if (limpo.scale() > 0) {
            throw erro(MSG_INTEIRA);
        }
        return limpo.scale() < 0 ? limpo.setScale(0) : limpo;
    }

    @Override
    public BigDecimal minimo(BigDecimal valor, UnidadeMaterial unidade) {
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        if (valor.signum() == 0) {
            return BigDecimal.ZERO;
        }
        if (valor.signum() < 0) {
            throw erro(MSG_MINIMO);
        }
        try {
            return quantidade(valor, unidade);
        } catch (HttpException e) {
            throw erro(MSG_MINIMO);
        }
    }

    @Override
    public LocalDate data(LocalDate valor) {
        LocalDate hoje = LocalDate.now(FUSO);
        if (valor == null) {
            return hoje;
        }
        if (valor.isAfter(hoje)) {
            throw erro(MSG_DATA);
        }
        return valor;
    }

    @Override
    public void observacao(String valor) {
        if (valor != null && valor.length() > OBSERVACAO_MAX) {
            throw erro(MSG_OBSERVACAO);
        }
    }

    private static HttpException erro(String mensagem) {
        return new HttpException(HttpStatus.BAD_REQUEST, mensagem);
    }
}
