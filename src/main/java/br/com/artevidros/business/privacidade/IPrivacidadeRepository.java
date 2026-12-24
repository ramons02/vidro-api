package br.com.artevidros.business.privacidade;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Consultas e gravações do módulo de privacidade (HU-32). Tudo por id; o texto sai decifrado pelos repositórios. */
public interface IPrivacidadeRepository {
    List<SolicitacaoDTO> listarSolicitacoes(LocalDate hoje);

    long registrarSolicitacao(String tipo, String titularTipo, long titularId, LocalDate recebidaEm, long usuarioId);

    /** Fecha pedidos abertos do tipo para o titular; devolve quantos. */
    int atenderAbertas(String tipo, String titularTipo, long titularId, String resultado, LocalDate reterAte);

    boolean clienteExiste(long id);

    boolean fornecedorExiste(long id);

    List<Map<String, Object>> orcamentosDoCliente(long clienteId);

    List<Map<String, Object>> agendamentosDoCliente(long clienteId);

    List<Map<String, Object>> contratosDoCliente(long clienteId);

    List<Map<String, Object>> recibosDoCliente(long clienteId);

    List<Map<String, Object>> lancamentosDoCliente(long clienteId);

    List<Map<String, Object>> materiaisDoFornecedor(long fornecedorId);

    long enviosTemperaDoFornecedor(long fornecedorId);

    /** Última data de emissão de documento fiscal do cliente (orçamento aprovado, contrato, recibo, lançamento). */
    Optional<LocalDate> ultimaEmissaoFiscalDoCliente(long clienteId);

    /** Vínculo fiscal: orçamento aprovado, contrato, recibo ou lançamento. */
    boolean clienteTemVinculoFiscal(long clienteId);

    /** Qualquer outro vínculo que impeça apagar a linha (orçamentos em andamento, agendamentos). */
    boolean clienteTemOutroVinculo(long clienteId);

    boolean fornecedorTemVinculo(long fornecedorId);

    void apagarCliente(long id);

    void apagarFornecedor(long id);

    /** Anonimiza nome, contato e endereço (e o documento quando {@code comDocumento}). */
    void anonimizarCliente(long id, boolean comDocumento);

    void anonimizarFornecedor(long id, boolean comNome);

    /** Fim da retenção: anonimiza o nome do titular nos documentos fiscais e o documento do cadastro. */
    void anonimizarDocumentosDoCliente(long clienteId);

    /** Pedidos de eliminação anonimizados cuja retenção terminou: pares (id do pedido, id do cliente). */
    List<long[]> retencoesVencidas(LocalDate hoje);

    void concluirRetencao(long solicitacaoId);
}
