package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.validations.GenericValidation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class TipologiaValidation extends GenericValidation<TipologiaModel> implements ITipologiaValidation {
    static final int NOME_MAX = 80;
    static final int FOLHAS_MIN = 1;
    static final int FOLHAS_MAX = 8;
    static final BigDecimal MEDIDA_MAX = new BigDecimal("99.9");
    static final String MSG_NOME = "Informe o nome da tipologia.";
    static final String MSG_FOLHAS = "O número de folhas deve ser de 1 a 8.";
    static final String MSG_LIMITE = "Valor fora do limite permitido.";
    private static final Pattern NUMERO = Pattern.compile("-?[0-9]+([.,][0-9]+)?");

    /** Confere o modelo já montado: nome, folhas e, em alumínio, linha e medidas. */
    @Override
    public void validar(TipologiaModel t) {
        List<ErroCampo> erros = new ArrayList<>();
        nome(t.getNome(), erros);
        if (t.getCategoria() == null) {
            erros.add(new ErroCampo("categoria", "Categoria inválida."));
        }
        if (t.getModelo() == null) {
            erros.add(new ErroCampo("modelo", "Modelo inválido."));
        }
        folhas(t.getFolhas(), erros);
        if (t.getCategoria() == CategoriaTipologia.ALUMINIO) {
            if (t.getLinhaAluminioId() == null) {
                erros.add(new ErroCampo("linhaAluminioId", "Escolha a linha do perfil."));
            }
            medida("trespasseCm", "O trespasse não pode ser negativo.", texto(t.getTrespasseCm()), erros);
            medida("descontoAlturaCm", "O desconto não pode ser negativo.", texto(t.getDescontoAlturaCm()), erros);
        }
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }

    @Override
    public List<ErroCampo> validarRequest(TipologiaRequest req) {
        List<ErroCampo> erros = new ArrayList<>();
        nome(req.nome(), erros);
        CategoriaTipologia categoria = categoria(req.categoria());
        if (categoria == null) {
            erros.add(new ErroCampo("categoria", "Categoria inválida."));
        }
        if (modelo(req.modelo()) == null) {
            erros.add(new ErroCampo("modelo", "Modelo inválido."));
        }
        folhas(req.folhas() == null ? 0 : req.folhas(), erros);
        if (categoria == CategoriaTipologia.ALUMINIO) {
            if (req.linhaAluminioId() == null) {
                erros.add(new ErroCampo("linhaAluminioId", "Escolha a linha do perfil."));
            }
            opcional("trespasseCm", "O trespasse não pode ser negativo.", req.trespasseCm(), erros);
            opcional("descontoAlturaCm", "O desconto não pode ser negativo.", req.descontoAlturaCm(), erros);
        }
        return erros;
    }

    static CategoriaTipologia categoria(String texto) {
        return enumDe(CategoriaTipologia.class, texto);
    }

    static ModeloTipologia modelo(String texto) {
        return enumDe(ModeloTipologia.class, texto);
    }

    private static <E extends Enum<E>> E enumDe(Class<E> tipo, String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, texto.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void nome(String nome, List<ErroCampo> erros) {
        String n = NormalizacaoTipologia.nome(nome);
        if (n.isEmpty()) {
            erros.add(new ErroCampo("nome", MSG_NOME));
        } else if (n.length() > NOME_MAX) {
            erros.add(new ErroCampo("nome", "O nome deve ter no máximo 80 caracteres."));
        }
    }

    private static void folhas(int folhas, List<ErroCampo> erros) {
        if (folhas < FOLHAS_MIN || folhas > FOLHAS_MAX) {
            erros.add(new ErroCampo("folhas", MSG_FOLHAS));
        }
    }

    /** Medida opcional: vazia é aceita (copia da linha). */
    private static void opcional(String campo, String msgNegativo, String texto, List<ErroCampo> erros) {
        if (texto != null && !texto.isBlank()) {
            medida(campo, msgNegativo, texto, erros);
        }
    }

    private static void medida(String campo, String msgNegativo, String texto, List<ErroCampo> erros) {
        BigDecimal v = ler(texto);
        if (v != null && v.signum() < 0) {
            erros.add(new ErroCampo(campo, msgNegativo));
        } else if (v == null || v.scale() > 1 || v.compareTo(MEDIDA_MAX) > 0) {
            erros.add(new ErroCampo(campo, MSG_LIMITE));
        }
    }

    private static String texto(BigDecimal v) {
        return v == null ? null : v.toPlainString();
    }

    /** Lê o texto como decimal (ponto ou vírgula) sem arredondar; nulo se não for número. */
    static BigDecimal ler(String texto) {
        if (texto == null || !NUMERO.matcher(texto.trim()).matches()) {
            return null;
        }
        return new BigDecimal(texto.trim().replace(',', '.'));
    }
}
