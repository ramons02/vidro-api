package br.com.artevidros.business.orcamentos;

import br.com.artevidros.business.orcamentos.calculo.Arredondamento;
import br.com.artevidros.business.orcamentos.esquadria.EsquadriaValidation;
import br.com.artevidros.core.dtos.ErroCampo;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class OrcamentoValidation implements IOrcamentoValidation {
    static final int DESCRICAO_MAX = 200;
    static final BigDecimal MEDIDA_MAX = new BigDecimal("1000.0");
    static final int QUANTIDADE_MAX = 999;
    static final String MSG_DESCRICAO = "Informe a descrição da obra.";
    static final String MSG_PERCENTUAL = "Informe a instalação de 0 a 100%.";
    static final String MSG_VALIDADE = "Informe a validade de 1 a 90 dias.";
    static final String MSG_VERSAO = "Informe a versão do orçamento.";
    static final String MSG_LARGURA = "Informe a largura.";
    static final String MSG_ALTURA = "Informe a altura.";
    static final String MSG_QUANTIDADE = "Informe a quantidade.";
    static final String MSG_TIPO = "Tipo de item inválido.";
    static final String MSG_DESCONTO = "O desconto deve ficar entre R$ 0,00 e o valor do orçamento.";
    static final String MSG_PAGAMENTO = "Escolha uma forma de pagamento válida.";
    static final String MSG_PRODUTO = "Escolha o produto.";
    static final String MSG_MODELO = "Modelo inválido para o produto.";
    static final String MSG_FOLHAS = "Quantidade de folhas inválida para o modelo.";
    static final String MSG_COR = "Cor de ferragem inválida.";

    private static final Pattern DESCONTO = Pattern.compile("[0-9]{1,12}(\\.[0-9]{1,2})?");
    private static final Pattern PERCENTUAL = Pattern.compile("[0-9]{1,3}(\\.[0-9]{1,2})?");
    private static final Pattern MEDIDA = Pattern.compile("[0-9]{1,5}(\\.[0-9]{1,6})?");
    private static final Pattern INTEIRO = Pattern.compile("[0-9]{1,4}");

    @Override
    public List<ErroCampo> validarRequest(OrcamentoRequest req, boolean salvamento) {
        List<ErroCampo> erros = new ArrayList<>();
        String descricao = descricao(req.descricao());
        if (descricao.isEmpty()) {
            erros.add(new ErroCampo("descricao", MSG_DESCRICAO));
        } else if (descricao.length() > DESCRICAO_MAX) {
            erros.add(new ErroCampo("descricao", "A descrição deve ter no máximo 200 caracteres."));
        }
        if (req.idLocal() != null && !req.idLocal().isBlank() && lerIdLocal(req.idLocal()) == null) {
            erros.add(new ErroCampo("idLocal", "Identificador local inválido."));
        }
        if (req.percentualInstalacao() != null && lerPercentual(req.percentualInstalacao()) == null) {
            erros.add(new ErroCampo("percentualInstalacao", MSG_PERCENTUAL));
        }
        if (req.validadeDias() != null && lerValidade(req.validadeDias()) == null) {
            erros.add(new ErroCampo("validadeDias", MSG_VALIDADE));
        }
        if (req.desconto() != null && lerDesconto(req.desconto()) == null) {
            erros.add(new ErroCampo("desconto", MSG_DESCONTO));
        }
        if (req.formaPagamento() != null && !req.formaPagamento().isBlank()
                && FormaPagamento.ler(req.formaPagamento()) == null) {
            erros.add(new ErroCampo("formaPagamento", MSG_PAGAMENTO));
        }
        if (salvamento && req.versao() == null) {
            erros.add(new ErroCampo("versao", MSG_VERSAO));
        }
        List<OrcamentoRequest.ItemRequest> itens = req.itens() == null ? List.of() : req.itens();
        for (int i = 0; i < itens.size(); i++) {
            validarItem(itens.get(i), i, erros);
        }
        return erros;
    }

    private static void validarItem(OrcamentoRequest.ItemRequest item, int indice, List<ErroCampo> erros) {
        String base = "itens[" + indice + "].";
        if (item == null) {
            erros.add(new ErroCampo("itens[" + indice + "]", MSG_TIPO));
            return;
        }
        boolean esquadria = "ESQUADRIA".equals(item.tipo());
        if (item.tipo() != null && !esquadria && !"VIDRO".equals(item.tipo())) {
            erros.add(new ErroCampo(base + "tipo", MSG_TIPO));
        }
        if (lerMedida(item.larguraCm()) == null) {
            erros.add(new ErroCampo(base + "larguraCm", MSG_LARGURA));
        }
        if (lerMedida(item.alturaCm()) == null) {
            erros.add(new ErroCampo(base + "alturaCm", MSG_ALTURA));
        }
        if (lerQuantidade(item.quantidade()) == null) {
            erros.add(new ErroCampo(base + "quantidade", MSG_QUANTIDADE));
        }
        if (esquadria) {
            EsquadriaValidation.validar(item, base, erros);
        } else {
            validarProduto(item, base, erros);
        }
    }

    /** Sem nenhum dos campos, o item não tem produto (HU-36); com algum, produto, modelo e folhas valem juntos. */
    private static void validarProduto(OrcamentoRequest.ItemRequest item, String base, List<ErroCampo> erros) {
        if (item.produto() == null && item.modeloPeca() == null && item.folhas() == null && item.corFerragem() == null) {
            return;
        }
        if (!CatalogoProduto.existeProduto(item.produto())) {
            erros.add(new ErroCampo(base + "produto", MSG_PRODUTO));
            return;
        }
        CatalogoProduto.Modelo modelo = CatalogoProduto.modeloDe(item.produto(), item.modeloPeca());
        if (modelo == null) {
            erros.add(new ErroCampo(base + "modeloPeca", MSG_MODELO));
        } else if (modelo.folhas().stream().noneMatch(n -> n.equals(lerQuantidade(item.folhas())))) {
            erros.add(new ErroCampo(base + "folhas", MSG_FOLHAS));
        }
        if (item.corFerragem() != null && !CatalogoProduto.existeCor(item.corFerragem())) {
            erros.add(new ErroCampo(base + "corFerragem", MSG_COR));
        }
    }

    /** Descrição sem espaços nas pontas e com espaços internos reduzidos. */
    public static String descricao(String texto) {
        return texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
    }

    /** UUID do texto ou nulo se inválido. */
    public static UUID lerIdLocal(String texto) {
        try {
            return UUID.fromString(texto.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Percentual de 0 a 100 com até duas casas, escala 2; nulo se inválido. */
    public static BigDecimal lerPercentual(String texto) {
        if (texto == null || !PERCENTUAL.matcher(texto.trim()).matches()) {
            return null;
        }
        BigDecimal v = new BigDecimal(texto.trim());
        return v.compareTo(new BigDecimal("100")) > 0 ? null : Arredondamento.dinheiro2(v);
    }

    /** Desconto em reais, não negativo e com até 2 casas, escala 2; nulo se inválido (a faixa superior é do serviço). */
    public static BigDecimal lerDesconto(String texto) {
        if (texto == null || !DESCONTO.matcher(texto.trim()).matches()) {
            return null;
        }
        return Arredondamento.dinheiro2(new BigDecimal(texto.trim()));
    }

    /** Validade de 1 a 90 dias; nulo se inválida. */
    public static Integer lerValidade(String texto) {
        if (texto == null || !INTEIRO.matcher(texto.trim()).matches()) {
            return null;
        }
        int v = Integer.parseInt(texto.trim());
        return v >= 1 && v <= 90 ? v : null;
    }

    /** Medida em cm arredondada a 1 casa (HALF_UP), maior que zero e até 1.000,0; nulo se inválida. */
    public static BigDecimal lerMedida(String texto) {
        if (texto == null || !MEDIDA.matcher(texto.trim()).matches()) {
            return null;
        }
        BigDecimal v = Arredondamento.meia1(new BigDecimal(texto.trim()));
        return v.signum() > 0 && v.compareTo(MEDIDA_MAX) <= 0 ? v : null;
    }

    /** Quantidade inteira de 1 a 999; nulo se inválida. */
    public static Integer lerQuantidade(String texto) {
        if (texto == null || !INTEIRO.matcher(texto.trim()).matches()) {
            return null;
        }
        int v = Integer.parseInt(texto.trim());
        return v >= 1 && v <= QUANTIDADE_MAX ? v : null;
    }
}
