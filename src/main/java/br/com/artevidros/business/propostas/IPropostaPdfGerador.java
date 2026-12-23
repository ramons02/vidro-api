package br.com.artevidros.business.propostas;

import java.io.IOException;

public interface IPropostaPdfGerador {
    /** Gera o PDF da proposta (A4). */
    byte[] gerar(PropostaDTO proposta) throws IOException;

    /** Gera o PDF com o bloco de assinatura (imagem PNG, data e hora, nome e código) no fim (HU-14). */
    byte[] gerarAssinada(PropostaDTO proposta, byte[] imagemPng) throws IOException;
}
