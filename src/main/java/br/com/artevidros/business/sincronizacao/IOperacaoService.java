package br.com.artevidros.business.sincronizacao;

public interface IOperacaoService {

    /**
     * Aplica uma operação do aparelho. Deve rodar dentro da transação da operação: erro de negócio (cliente ou
     * orçamento inexistente, orçamento já enviado, dados inválidos) sai como exceção e a operação inteira é desfeita.
     */
    ResultadoOperacaoDTO aplicar(java.util.UUID chave, TipoOperacao tipo, OperacoesRequest.Operacao operacao);
}
