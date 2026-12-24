package br.com.artevidros.propostas;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.PropostaDTO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Propostas fictícias para os testes do gerador de PDF. */
final class ExemplosProposta {
    private ExemplosProposta() {}

    static PropostaDTO exemplo(StatusOrcamento status) {
        boolean enviada = status != StatusOrcamento.RASCUNHO;
        PropostaDTO.Validade validade = enviada
                ? new PropostaDTO.Validade(15, LocalDate.of(2027, 1, 7), "válida até 07/01/2027")
                : new PropostaDTO.Validade(15, null, "válida por 15 dias a partir do envio");
        return new PropostaDTO("#0148", status, LocalDate.of(2026, 12, 23), validade,
                new PropostaDTO.Cliente("Maria Fernandes"), "Box de banheiro",
                List.of(new PropostaDTO.Item(1, "Vidro Temperado incolor 8mm", "120,0 x 190,0 cm, 1 un", "866.40"),
                        new PropostaDTO.Item(2, "Janela 4 folhas, Suprema 25, Branco",
                                "Vão 200,0 x 120,0 cm, vidro Temperado incolor 8mm", "1668.96")),
                "2535.36", new PropostaDTO.Instalacao("15.00", "380.30"), "0.00", null, "2915.66", null);
    }

    static PropostaDTO comItens(int quantidade) {
        PropostaDTO base = exemplo(StatusOrcamento.ENVIADO);
        List<PropostaDTO.Item> itens = new ArrayList<>();
        for (int i = 1; i <= quantidade; i++) {
            itens.add(new PropostaDTO.Item(i, "Vidro item numero " + i, "100,0 x 100,0 cm, 1 un", "10.00"));
        }
        return new PropostaDTO(base.numeroFormatado(), base.status(), base.emitidaEm(), base.validade(), base.cliente(),
                base.descricao(), itens, "100.00", base.instalacao(), "0.00", null, base.valorTotal(), null);
    }
}
