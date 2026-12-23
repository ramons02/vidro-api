package br.com.artevidros.business.orcamentos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Leitura da lista: orçamento com o nome do cliente e a marca de assinatura (HU-15). */
public record OrcamentoResumoModel(Long id, UUID idLocal, int numero, String clienteNome, String descricao,
        BigDecimal valorTotal, StatusOrcamento status, OffsetDateTime enviadoEm, OffsetDateTime decididoEm,
        boolean assinado, OffsetDateTime atualizadoEm) {}
