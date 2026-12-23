package br.com.artevidros.business.orcamentos;

/** Converte a leitura da lista no DTO da tela. */
final class OrcamentoResumoMapper {
    private OrcamentoResumoMapper() {}

    static OrcamentoResumoDTO paraDto(OrcamentoResumoModel m) {
        return new OrcamentoResumoDTO(m.id(), m.idLocal(), m.numero(), OrcamentoMapper.numeroFormatado(m.numero()),
                m.clienteNome(), m.descricao(), m.valorTotal().toPlainString(), m.status(), m.enviadoEm(),
                m.decididoEm(), m.assinado(), m.atualizadoEm());
    }
}
