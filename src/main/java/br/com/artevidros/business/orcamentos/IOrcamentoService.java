package br.com.artevidros.business.orcamentos;

public interface IOrcamentoService {

    /** Resultado da criação: {@code criado} é falso quando o {@code idLocal} já existia (reenvio da fila). */
    record ResultadoCriacao(OrcamentoDTO orcamento, boolean criado) {}

    ResultadoCriacao criar(OrcamentoRequest req);

    OrcamentoDTO buscarPorId(Long id);

    /** Salva o rascunho: confere a versão, recalcula tudo com os preços vigentes e soma 1 à versão. */
    OrcamentoDTO salvar(Long id, OrcamentoRequest req);

    /** Congela o orçamento (envio, HU-13): a partir daqui nenhuma gravação nem preço o altera. */
    void congelar(Long id);
}
