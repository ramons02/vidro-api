package br.com.artevidros.business.planocorte;

public interface IPlanoCorteService {

    /** Arquivo gerado na hora; a API não o guarda. */
    record Arquivo(byte[] bytes, String nome) {}

    /** Monta o plano do orçamento Aprovado a cada chamada; nada é guardado. */
    PlanoCorteDTO plano(Long orcamentoId);

    /** PDF do plano; recusa se houver pendências. */
    Arquivo pdf(Long orcamentoId);

    /** Registra o envio já concluído no aparelho; recusa se houver pendências. */
    PlanoCorteDTO.Envio registrarEnvio(Long orcamentoId, Long usuarioId);
}
