package br.com.artevidros.business.resumofiscal;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.orcamentos.FormaPagamento;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.TipoItemOrcamento;
import br.com.artevidros.business.vidracaria.DadosVidracariaDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/**
 * Monta o resumo a partir do orçamento congelado e dos cadastros atuais. Classe pura: materiais são os itens, serviço é
 * a instalação, e o total é o do orçamento (materiais mais serviços menos desconto).
 */
public final class ResumoFiscalMontador {
    static final String SEM_SERVICO = "Sem serviço cobrado neste orçamento.";
    static final String SEM_TELEFONE = "Não informado";
    static final String SEM_PAGAMENTO = "Não informada";

    private ResumoFiscalMontador() {}

    public static ResumoFiscalDTO montar(OrcamentoDTO o, ClienteModel c, DadosVidracariaDTO v, FiscalProperties fiscal,
            boolean solicitarNf) {
        List<ResumoFiscalDTO.Material> materiais = new ArrayList<>();
        int n = 1;
        for (OrcamentoDTO.ItemDTO i : o.itens()) {
            BigDecimal subtotal = new BigDecimal(i.valorItem());
            int qtd = Math.max(1, i.quantidade());
            BigDecimal unitario = subtotal.divide(BigDecimal.valueOf(qtd), 2, RoundingMode.HALF_UP);
            materiais.add(new ResumoFiscalDTO.Material(n++, descricaoItem(i), qtd, unitario, subtotal));
        }
        BigDecimal instalacao = new BigDecimal(o.valorInstalacao());
        String descServico = instalacao.signum() == 0 ? SEM_SERVICO : "Instalação dos itens do orçamento";
        ResumoFiscalDTO.Servico servico = new ResumoFiscalDTO.Servico(descServico, fiscal.codigoServico(),
                fiscal.descricaoServico(), instalacao);
        FormaPagamento fp = o.formaPagamento();
        return new ResumoFiscalDTO(
                new ResumoFiscalDTO.Vidracaria(v.nome(), formatarDocumento(v.cnpj()),
                        endereco(v.logradouro(), v.numero(), v.bairro(), v.cidade(), v.uf(), v.cep()),
                        contato(v.telefone(), v.email())),
                o.numeroFormatado(), o.dataConclusao(), solicitarNf,
                new ResumoFiscalDTO.Tomador(c.getNome(), formatarDocumento(c.getDocumento()),
                        endereco(c.getEndereco(), c.getNumero(), c.getBairro(), c.getCidade(), c.getUf(), c.getCep()),
                        c.getTelefone() == null || c.getTelefone().isBlank() ? SEM_TELEFONE
                                : formatarTelefone(c.getTelefone())),
                materiais, new BigDecimal(o.valorItens()), servico, new BigDecimal(o.desconto()),
                new BigDecimal(o.valorTotal()), fp == null ? SEM_PAGAMENTO : fp.rotulo());
    }

    private static String descricaoItem(OrcamentoDTO.ItemDTO i) {
        StringBuilder sb = new StringBuilder();
        if (i.tipo() == TipoItemOrcamento.ESQUADRIA && i.esquadria() != null) {
            sb.append(i.esquadria().tipologiaNome()).append(" em ").append(i.esquadria().linhaNome());
            if (i.esquadria().corNome() != null) {
                sb.append(", ").append(i.esquadria().corNome());
            }
            sb.append(" com ");
        }
        sb.append(i.vidroNome()).append(", ").append(medida(i.larguraCm())).append(" x ").append(medida(i.alturaCm()))
                .append(" cm");
        return sb.toString();
    }

    private static String medida(String v) {
        BigDecimal d = new BigDecimal(v).stripTrailingZeros();
        return (d.scale() < 0 ? d.setScale(0) : d).toPlainString().replace('.', ',');
    }

    static String endereco(String logradouro, String numero, String bairro, String cidade, String uf, String cep) {
        StringJoiner j = new StringJoiner(", ");
        String rua = logradouro == null ? "" : logradouro.trim();
        if (numero != null && !numero.isBlank()) {
            rua = rua + ", " + numero.trim();
        }
        j.add(rua);
        if (bairro != null && !bairro.isBlank()) {
            j.add(bairro.trim());
        }
        j.add(cidade + "/" + uf);
        return j + ", CEP " + formatarCep(cep);
    }

    private static String contato(String telefone, String email) {
        StringJoiner j = new StringJoiner(" | ");
        if (telefone != null && !telefone.isBlank()) {
            j.add(formatarTelefone(telefone));
        }
        if (email != null && !email.isBlank()) {
            j.add(email);
        }
        return j.length() == 0 ? SEM_TELEFONE : j.toString();
    }

    static String formatarCep(String cep) {
        return cep != null && cep.length() == 8 ? cep.substring(0, 5) + "-" + cep.substring(5) : String.valueOf(cep);
    }

    public static String formatarTelefone(String t) {
        String d = t.replaceAll("\\D", "");
        if (d.length() == 11) {
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 7) + "-" + d.substring(7);
        }
        if (d.length() == 10) {
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 6) + "-" + d.substring(6);
        }
        return t;
    }

    public static String formatarDocumento(String d) {
        if (d == null) {
            return "";
        }
        if (d.length() == 11) {
            return d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
        }
        if (d.length() == 14) {
            return d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/" + d.substring(8, 12) + "-"
                    + d.substring(12);
        }
        return d;
    }
}
