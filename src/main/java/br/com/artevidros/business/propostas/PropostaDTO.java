package br.com.artevidros.business.propostas;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import java.time.LocalDate;
import java.util.List;

/** Folha da proposta: o mesmo conteúdo do PDF. Valores decimais saem como texto com ponto. O {@code desconto} (reais, "0.00" se não houver) já está descontado em
 * {@code valorTotal}; {@code formaPagamento} é o rótulo (por exemplo "Pix") ou nulo (HU-30). Sem dados de contato. */
public record PropostaDTO(String numeroFormatado, StatusOrcamento status, LocalDate emitidaEm, Validade validade,
        Cliente cliente, String descricao, List<Item> itens, String valorItens, Instalacao instalacao,
        String desconto, String formaPagamento, String valorTotal, Assinatura assinatura) {

    public record Validade(int dias, LocalDate validoAte, String texto) {}

    public record Cliente(String nome) {}

    public record Item(int posicao, String descricao, String detalhe, String valor) {}

    public record Instalacao(String percentual, String valor) {}

    /** Resumo da assinatura (HU-14); a imagem não faz parte da folha. */
    public record Assinatura(String assinadoEmTexto, String assinadoPor, String codigoVerificacao) {}
}
