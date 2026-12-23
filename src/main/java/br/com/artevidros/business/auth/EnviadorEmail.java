package br.com.artevidros.business.auth;

/** Porta de saída de e-mail; a implantação usa SMTP e os testes usam um duplo. */
public interface EnviadorEmail {

    /** Envia a mensagem; lança exceção se não conseguir. */
    void enviar(MensagemEmail mensagem);
}
