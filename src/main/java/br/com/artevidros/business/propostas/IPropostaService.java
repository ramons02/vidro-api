package br.com.artevidros.business.propostas;

public interface IPropostaService {

    /** PDF pronto para devolver, com o nome sugerido do arquivo. */
    record Arquivo(byte[] bytes, String nome) {}

    /** Folha da proposta de um orçamento (mesmo conteúdo do PDF). */
    PropostaDTO proposta(Long orcamentoId);

    /** Rascunho: gera na hora, sem gravar. Demais status: o arquivo gravado (regenerado se faltar). */
    Arquivo pdf(Long orcamentoId);

    /** Envia (ou reenvia) a proposta: congela, gera o PDF, cria o link e monta a mensagem do WhatsApp. */
    EnvioDTO enviar(Long orcamentoId);

    /** SHA-256 do PDF mais recente sem assinatura, o documento que o cliente assina (HU-14). */
    String hashDocumento(Long orcamentoId);

    /** Gera, grava e registra a nova versão do PDF com a assinatura já gravada do orçamento (HU-14). */
    void gerarVersaoAssinada(Long orcamentoId);

    /** PDF pelo link público; vazio para token inexistente, expirado ou revogado. */
    java.util.Optional<Arquivo> pdfPublico(String token);
}
