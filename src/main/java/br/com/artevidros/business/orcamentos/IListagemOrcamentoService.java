package br.com.artevidros.business.orcamentos;

public interface IListagemOrcamentoService {

    /** Status inválido responde 400; página e tamanho fora da faixa viram o padrão e o máximo. */
    PaginaDTO<OrcamentoResumoDTO> listar(String status, String busca, Integer pagina, Integer tamanho);
}
