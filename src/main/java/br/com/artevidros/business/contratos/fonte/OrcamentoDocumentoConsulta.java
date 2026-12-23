package br.com.artevidros.business.contratos.fonte;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import java.math.BigDecimal;
import java.util.Optional;

/** Dados do orçamento e do cliente de que contratos e recibos precisam (HU-27), lidos na hora e não gravados. */
public interface OrcamentoDocumentoConsulta {

    /** {@code telefone} é o do cadastro, em dígitos, ou nulo; {@code objeto} descreve o serviço do orçamento. */
    record Dados(long orcamentoId, String numero, StatusOrcamento status, BigDecimal valorTotal, String objeto,
            String clienteNome, String telefone) {}

    Optional<Dados> buscar(long orcamentoId);
}
