package br.com.artevidros.business.orcamentos;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Linha da lista de orçamentos (HU-15). O valor sai como texto com ponto. */
public record OrcamentoResumoDTO(Long id, UUID idLocal, int numero, String numeroFormatado, String clienteNome,
        String descricao, String valorTotal, StatusOrcamento status, OffsetDateTime enviadoEm,
        OffsetDateTime decididoEm, boolean assinado, OffsetDateTime atualizadoEm) {}
