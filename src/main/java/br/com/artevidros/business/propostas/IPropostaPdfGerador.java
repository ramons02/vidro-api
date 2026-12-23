package br.com.artevidros.business.propostas;

import java.io.IOException;

public interface IPropostaPdfGerador {
    /** Gera o PDF da proposta (A4). */
    byte[] gerar(PropostaDTO proposta) throws IOException;
}
