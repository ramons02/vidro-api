package br.com.artevidros.business.faturamento;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Regras de campo (FR-005 e FR-006). As mensagens nunca repetem o que foi digitado. */
@Component
public class FaturamentoValidation {
    static final String MSG_VALOR = "Informe um valor maior que zero.";
    static final String MSG_DATA_FUTURA = "A data não pode ser futura.";
    static final String MSG_DATA = "Informe a data da venda.";
    static final String MSG_DESCRICAO = "Informe a descrição (até 120 caracteres).";
    static final String MSG_VIGENCIA = "A vigência deve estar dentro do ano do limite.";
    static final String MSG_ABERTURA = "Informe uma data de abertura válida.";
    static final String MSG_ANO = "Informe um ano válido.";
    private static final int ANO_MIN = 2000;
    private static final int ANO_MAX = 2100;

    public int ano(int ano) {
        if (ano < ANO_MIN || ano > ANO_MAX) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_ANO);
        }
        return ano;
    }

    public BigDecimal limite(BigDecimal valor) {
        List<ErroCampo> erros = new ArrayList<>();
        BigDecimal v = valor(valor, erros);
        lancar(erros);
        return v;
    }

    /** A vigência, se informada, cai dentro do ano do limite. */
    public LocalDate vigencia(int ano, LocalDate vigencia) {
        if (vigencia != null && vigencia.getYear() != ano) {
            throw new CamposInvalidosException(MSG_VIGENCIA, List.of(new ErroCampo("vigenciaInicio", MSG_VIGENCIA)));
        }
        return vigencia;
    }

    public LocalDate abertura(LocalDate abertura) {
        if (abertura != null && (abertura.getYear() < ANO_MIN || abertura.getYear() > ANO_MAX)) {
            throw new CamposInvalidosException(MSG_ABERTURA, List.of(new ErroCampo("dataAbertura", MSG_ABERTURA)));
        }
        return abertura;
    }

    /** Valida data, valor e descrição de uma vez; devolve os valores normalizados. */
    public VendaExternaRequest venda(VendaExternaRequest r, LocalDate hoje) {
        List<ErroCampo> erros = new ArrayList<>();
        LocalDate data = r == null ? null : r.data();
        if (data == null) {
            erros.add(new ErroCampo("data", MSG_DATA));
        } else if (data.isAfter(hoje)) {
            erros.add(new ErroCampo("data", MSG_DATA_FUTURA));
        }
        BigDecimal valor = valor(r == null ? null : r.valor(), erros);
        String descricao = r == null || r.descricao() == null ? "" : r.descricao().trim();
        if (descricao.isEmpty() || descricao.length() > 120) {
            erros.add(new ErroCampo("descricao", MSG_DESCRICAO));
        }
        lancar(erros);
        return new VendaExternaRequest(data, valor, descricao);
    }

    private static BigDecimal valor(BigDecimal valor, List<ErroCampo> erros) {
        BigDecimal v = valor == null ? null : valor.setScale(2, RoundingMode.HALF_UP);
        if (v == null || v.signum() <= 0) {
            erros.add(new ErroCampo("valor", MSG_VALOR));
        }
        return v;
    }

    private static void lancar(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
