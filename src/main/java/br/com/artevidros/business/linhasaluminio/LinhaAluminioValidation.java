package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.validations.GenericValidation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class LinhaAluminioValidation extends GenericValidation<LinhaAluminioModel>
        implements ILinhaAluminioValidation {
    static final int NOME_MAX = 80;
    static final BigDecimal PRECO_MAX = new BigDecimal("99999.99");
    static final BigDecimal MEDIDA_MAX = new BigDecimal("99.9");
    static final String MSG_LIMITE = "Valor fora do limite permitido.";
    private static final Pattern NUMERO = Pattern.compile("-?[0-9]+([.,][0-9]+)?");

    @Override
    public void validar(LinhaAluminioModel l) {
        List<ErroCampo> erros = validarCampos(l.getNome(), texto(l.getPrecoMetro()), texto(l.getTrespasseCm()),
                texto(l.getDescontoAlturaCm()), texto(l.getDescontoVidroLarguraCm()),
                texto(l.getDescontoVidroAlturaCm()));
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }

    @Override
    public List<ErroCampo> validarRequest(LinhaAluminioRequest req) {
        return validarCampos(req.nome(), req.precoMetro(), req.trespasseCm(), req.descontoAlturaCm(),
                req.descontoVidroLarguraCm(), req.descontoVidroAlturaCm());
    }

    private static String texto(BigDecimal v) {
        return v == null ? null : v.toPlainString();
    }

    private List<ErroCampo> validarCampos(String nome, String preco, String trespasse, String desconto,
            String vidroLargura, String vidroAltura) {
        List<ErroCampo> erros = new ArrayList<>();
        String n = NormalizacaoLinha.nome(nome);
        if (n.isEmpty()) {
            erros.add(new ErroCampo("nome", "Informe o nome da linha."));
        } else if (n.length() > NOME_MAX) {
            erros.add(new ErroCampo("nome", "O nome deve ter no máximo 80 caracteres."));
        }
        BigDecimal p = ler(preco);
        if (preco == null || preco.isBlank() || (p != null && p.signum() <= 0)) {
            erros.add(new ErroCampo("precoMetro", "Informe um preço maior que zero."));
        } else if (p == null || p.scale() > 2 || p.compareTo(PRECO_MAX) > 0) {
            erros.add(new ErroCampo("precoMetro", MSG_LIMITE));
        }
        medida("trespasseCm", "trespasse", "O trespasse não pode ser negativo.", trespasse, erros);
        medida("descontoAlturaCm", "desconto", "O desconto não pode ser negativo.", desconto, erros);
        medidaOpcional("descontoVidroLarguraCm", vidroLargura, erros);
        medidaOpcional("descontoVidroAlturaCm", vidroAltura, erros);
        return erros;
    }

    /** Folga de vidro: opcional; quando informada, não negativa, uma casa decimal, até 99,9. */
    private static void medidaOpcional(String campo, String texto, List<ErroCampo> erros) {
        if (texto == null || texto.isBlank()) {
            return;
        }
        BigDecimal v = ler(texto);
        if (v != null && v.signum() < 0) {
            erros.add(new ErroCampo(campo, "O desconto de vidro não pode ser negativo."));
        } else if (v == null || v.scale() > 1 || v.compareTo(MEDIDA_MAX) > 0) {
            erros.add(new ErroCampo(campo, MSG_LIMITE));
        }
    }

    private static void medida(String campo, String rotulo, String msgNegativo, String texto, List<ErroCampo> erros) {
        if (texto == null || texto.isBlank()) {
            erros.add(new ErroCampo(campo, "Informe o " + rotulo + "."));
            return;
        }
        BigDecimal v = ler(texto);
        if (v != null && v.signum() < 0) {
            erros.add(new ErroCampo(campo, msgNegativo));
        } else if (v == null || v.scale() > 1 || v.compareTo(MEDIDA_MAX) > 0) {
            erros.add(new ErroCampo(campo, MSG_LIMITE));
        }
    }

    /** Lê o texto como decimal (ponto ou vírgula) sem arredondar; nulo se não for número. */
    static BigDecimal ler(String texto) {
        if (texto == null || !NUMERO.matcher(texto.trim()).matches()) {
            return null;
        }
        return new BigDecimal(texto.trim().replace(',', '.'));
    }
}
