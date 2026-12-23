package br.com.artevidros.business.projetotempera;

public interface IProjetoTemperaService {

    /** Arquivo gerado na hora; a API não o guarda. */
    record Arquivo(byte[] bytes, String nome) {}

    /** Monta a lista de vidros do orçamento Aprovado a cada chamada. */
    ProjetoTemperaDTO projeto(Long orcamentoId);

    /** Salva lapidação e furos do item e devolve a peça atualizada. */
    ProjetoTemperaDTO.Peca salvarItem(Long orcamentoId, Long itemId, ProjetoTemperaItemRequest req);

    /** Copia as folgas atuais das linhas para os itens de esquadria, enquanto não houver envio registrado. */
    ProjetoTemperaDTO atualizarFolgas(Long orcamentoId);

    /** PDF do projeto técnico do fornecedor (nulo para "Sem fornecedor"). */
    Arquivo pdf(Long orcamentoId, Long fornecedorId);

    /** Registra o envio já concluído no aparelho. */
    ProjetoTemperaDTO.Envio registrarEnvio(Long orcamentoId, EnvioTemperaRequest req, Long usuarioId);
}
