package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;

public interface IListaComprasService {

    /** Arquivo gerado na hora; a API não o guarda. */
    record Arquivo(byte[] bytes, String nome) {}

    /** Calcula a lista do orçamento Aprovado a cada chamada; nada é gravado. */
    ListaComprasDTO gerar(Long orcamentoId, boolean abaterEstoque);

    /** Mesma lista em .xlsx, gerada na hora e sem dados pessoais do cliente. */
    Arquivo excel(Long orcamentoId, boolean abaterEstoque);
}
