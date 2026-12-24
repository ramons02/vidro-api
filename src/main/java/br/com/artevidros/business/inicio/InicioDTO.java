package br.com.artevidros.business.inicio;

import java.time.OffsetDateTime;
import java.util.List;

/** Resumo da tela Início, em uma única resposta (HU-23). Sem telefone, endereço, e-mail, hash ou token. */
public record InicioDTO(String usuarioNome, String mesReferencia, IndicadoresDTO indicadores,
        List<OrcamentoResumoDTO> ultimosOrcamentos, List<CompromissoResumoDTO> proximosCompromissos,
        OffsetDateTime geradoEm) {}
