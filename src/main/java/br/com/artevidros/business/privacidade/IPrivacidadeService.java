package br.com.artevidros.business.privacidade;

import java.util.List;
import java.util.Map;

public interface IPrivacidadeService {
    SituacaoPrivacidadeDTO situacao();

    List<SolicitacaoDTO> solicitacoes();

    /** Registra o pedido (sem dado pessoal) e devolve o registro. */
    SolicitacaoDTO registrar(SolicitacaoRequest req, long usuarioId);

    /** Relatório de acesso do titular ({@code clientes} ou {@code fornecedores}); fecha os pedidos de acesso abertos. */
    Map<String, Object> dadosDoTitular(String tipo, long id);

    /** Elimina ou anonimiza o cadastro, conforme o vínculo fiscal, e registra o desfecho. */
    EliminacaoDTO eliminar(String tipo, long id, EliminacaoRequest req, long usuarioId);

    /** Fim da retenção legal: anonimiza o que foi mantido para os documentos fiscais. Devolve quantos titulares. */
    int concluirRetencoes();
}
