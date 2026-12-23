package br.com.artevidros.business.materiais;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.validations.GenericValidation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class MaterialValidation extends GenericValidation<MaterialModel> implements IMaterialValidation {
    static final int NOME_MAX = 120;
    static final BigDecimal PRECO_MIN = new BigDecimal("0.01");
    static final BigDecimal PRECO_MAX = new BigDecimal("999999.99");
    private static final Pattern PRECO = Pattern.compile("-?[0-9]+(\\.[0-9]{1,2})?");

    static final int ESPESSURA_MIN = 2;
    static final int ESPESSURA_MAX = 30;
    static final String MSG_SO_VIDRO = "Espessura e temperado só valem para vidro.";
    static final String MSG_PARES = "Vidro usa unidade m²; as demais categorias usam un, kit ou barra.";
    static final String MSG_PRECO_FORMATO = "Informe o preço com vírgula e até 2 casas decimais.";
    static final String MSG_PRECO_FAIXA = "O preço deve ser de R$ 0,01 até R$ 999.999,99.";

    /** Última barreira sobre o modelo já normalizado. */
    @Override
    public void validar(MaterialModel m) {
        List<ErroCampo> erros = new ArrayList<>();
        validarNome(m.getNome(), erros);
        if (m.getCategoria() == null) {
            erros.add(new ErroCampo("categoria", "Escolha a categoria."));
        }
        if (m.getUnidade() == null) {
            erros.add(new ErroCampo("unidade", "Escolha a unidade."));
        }
        if (m.getCategoria() != null && m.getUnidade() != null && !parValido(m.getCategoria(), m.getUnidade())) {
            erros.add(new ErroCampo("unidade", MSG_PARES));
        }
        if (m.getPreco() == null || m.getPreco().compareTo(PRECO_MIN) < 0 || m.getPreco().compareTo(PRECO_MAX) > 0
                || m.getPreco().scale() > 2) {
            erros.add(new ErroCampo("preco", MSG_PRECO_FAIXA));
        }
        validarVidro(m.getCategoria(), m.getEspessuraMm(), m.isTemperado(), erros);
        lancarSeHouver(erros);
    }

    @Override
    public List<ErroCampo> validarRequest(MaterialRequest req) {
        List<ErroCampo> erros = new ArrayList<>();
        validarNome(req.nome(), erros);
        CategoriaMaterial categoria = categoria(req.categoria());
        UnidadeMaterial unidade = unidade(req.unidade());
        if (categoria == null) {
            erros.add(new ErroCampo("categoria", "Escolha a categoria."));
        }
        if (unidade == null) {
            erros.add(new ErroCampo("unidade", "Escolha a unidade."));
        } else if (categoria != null && !parValido(categoria, unidade)) {
            erros.add(new ErroCampo("unidade", MSG_PARES));
        }
        String erroPreco = erroDoPreco(req.preco());
        if (erroPreco != null) {
            erros.add(new ErroCampo("preco", erroPreco));
        }
        validarVidro(categoria, req.espessuraMm(), Boolean.TRUE.equals(req.temperado()), erros);
        return erros;
    }

    /** Espessura (2 a 30 mm) e indicador de temperado só valem para a categoria Vidro (HU-16). */
    private static void validarVidro(CategoriaMaterial categoria, Integer espessura, boolean temperado,
            List<ErroCampo> erros) {
        if (categoria == null) {
            return;
        }
        if (categoria != CategoriaMaterial.VIDRO) {
            if (espessura != null || temperado) {
                erros.add(new ErroCampo("espessuraMm", MSG_SO_VIDRO));
            }
        } else if (espessura != null && (espessura < ESPESSURA_MIN || espessura > ESPESSURA_MAX)) {
            erros.add(new ErroCampo("espessuraMm", "A espessura deve ser de 2 a 30 mm."));
        }
    }

    private static void validarNome(String nome, List<ErroCampo> erros) {
        String n = NormalizacaoMaterial.nome(nome);
        if (n.isEmpty()) {
            erros.add(new ErroCampo("nome", "Informe o nome do material."));
        } else if (n.length() > NOME_MAX) {
            erros.add(new ErroCampo("nome", "O nome deve ter no máximo 120 caracteres."));
        }
    }

    /** Mensagem do erro do preço digitado (texto decimal com ponto) ou nulo se estiver válido. Nunca arredonda. */
    static String erroDoPreco(String texto) {
        if (texto == null || texto.isBlank()) {
            return "Informe o preço.";
        }
        if (!PRECO.matcher(texto.trim()).matches()) {
            return MSG_PRECO_FORMATO;
        }
        BigDecimal valor = new BigDecimal(texto.trim());
        if (valor.compareTo(PRECO_MIN) < 0 || valor.compareTo(PRECO_MAX) > 0) {
            return MSG_PRECO_FAIXA;
        }
        return null;
    }

    /** Lê um preço já validado e devolve com escala 2. */
    public static BigDecimal lerPreco(String texto) {
        return new BigDecimal(texto.trim()).setScale(2);
    }

    static boolean parValido(CategoriaMaterial categoria, UnidadeMaterial unidade) {
        return (categoria == CategoriaMaterial.VIDRO) == (unidade == UnidadeMaterial.M2);
    }

    static CategoriaMaterial categoria(String texto) {
        return texto == null ? null : java.util.Arrays.stream(CategoriaMaterial.values())
                .filter(c -> c.name().equals(texto.trim())).findFirst().orElse(null);
    }

    static UnidadeMaterial unidade(String texto) {
        return texto == null ? null : java.util.Arrays.stream(UnidadeMaterial.values())
                .filter(u -> u.name().equals(texto.trim())).findFirst().orElse(null);
    }

    private static void lancarSeHouver(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
