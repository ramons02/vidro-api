package br.com.artevidros.business.orcamentos;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrcamentoModel extends BaseModel {
    private UUID idLocal;
    private int numero;
    private Long clienteId;
    /** Preenchido só na leitura, pela junção com clientes. */
    private String clienteNome;
    private String descricao;
    private StatusOrcamento status = StatusOrcamento.RASCUNHO;
    private BigDecimal percentualInstalacao;
    private int validadeDias;
    private BigDecimal areaTotalM2;
    private BigDecimal valorItens;
    private BigDecimal valorInstalacao;
    private BigDecimal valorTotal;
    /** Desconto em reais (HU-30); {@code valorTotal} já sai líquido dele. */
    private BigDecimal desconto = BigDecimal.ZERO.setScale(2);
    private FormaPagamento formaPagamento;
    /** Só em orçamento Aprovado (HU-30); não altera valores. */
    private java.time.LocalDate dataConclusao;
    /** Pedido de nota fiscal (HU-29); sempre verdadeiro para cliente com CNPJ. */
    private boolean solicitarNf;
    private int versao;
    private OffsetDateTime atualizadoEm;
    /** Horário da última edição aceita (HU-22); decide o conflito entre aparelhos. */
    private OffsetDateTime editadoEm;
    private OffsetDateTime congeladoEm;
    /** Preenchidos no envio da proposta (HU-13). */
    private OffsetDateTime enviadoEm;
    private java.time.LocalDate validoAte;
    /** Preenchidos quando o Administrador aprova ou recusa (HU-15). */
    private OffsetDateTime decididoEm;
    private Long decididoPor;
}
