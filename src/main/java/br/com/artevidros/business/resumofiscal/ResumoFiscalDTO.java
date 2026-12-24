package br.com.artevidros.business.resumofiscal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Conteúdo do resumo fiscal (HU-29). Só vive em memória até virar PDF; nunca é gravado nem registrado em log. */
public record ResumoFiscalDTO(Vidracaria vidracaria, String numeroOs, LocalDate dataConclusao, boolean solicitarNf,
        Tomador tomador, List<Material> materiais, BigDecimal subtotalMateriais, Servico servico, BigDecimal desconto,
        BigDecimal valorTotal, String formaPagamento) {

    public record Vidracaria(String nome, String cnpj, String endereco, String contato) {}

    public record Tomador(String nome, String documento, String endereco, String telefone) {}

    public record Material(int item, String descricao, int quantidade, BigDecimal valorUnitario, BigDecimal subtotal) {}

    public record Servico(String descricao, String codigo, String codigoDescricao, BigDecimal subtotal) {}
}
