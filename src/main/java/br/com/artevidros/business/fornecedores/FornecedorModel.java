package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.domains.BaseModel;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FornecedorModel extends BaseModel {
    private String nome;
    /** Só dígitos (10 ou 11), nulo quando não informado. */
    private String telefone;
    private String whatsapp;
    private String descricao;
    private int prazoMedioDias;
    private Set<CategoriaFornecedor> categorias = EnumSet.noneOf(CategoriaFornecedor.class);
    /** Material ativo vinculado mais envios de têmpera; preenchido pelas consultas do repositório. */
    private long usos;
}
