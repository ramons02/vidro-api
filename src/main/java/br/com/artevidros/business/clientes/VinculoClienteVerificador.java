package br.com.artevidros.business.clientes;

/**
 * Contrato para os módulos de orçamentos e obras informarem se o cliente tem registros ligados a ele. A remoção do
 * cliente consulta todas as implementações disponíveis; sem nenhuma, nunca há vínculo.
 */
public interface VinculoClienteVerificador {

    boolean possuiVinculo(long clienteId);
}
