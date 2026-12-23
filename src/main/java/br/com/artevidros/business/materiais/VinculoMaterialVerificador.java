package br.com.artevidros.business.materiais;

/**
 * Contrato para os módulos que referenciam material (orçamentos, estoque e demais) informarem se o material está em
 * uso. A remoção e a troca de categoria ou unidade consultam todas as implementações disponíveis; sem nenhuma, o
 * material nunca está em uso.
 */
public interface VinculoMaterialVerificador {

    boolean emUso(long materialId);
}
