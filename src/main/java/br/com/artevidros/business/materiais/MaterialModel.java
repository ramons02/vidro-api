package br.com.artevidros.business.materiais;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MaterialModel extends BaseModel {
    private String nome;
    private String nomeBusca;
    private CategoriaMaterial categoria;
    private UnidadeMaterial unidade;
    private BigDecimal preco;
    private OffsetDateTime precoAtualizadoEm;
    private OffsetDateTime atualizadoEm;
    /** Só para a categoria Vidro (HU-16): espessura em mm e indicador de vidro temperado. */
    private Integer espessuraMm;
    private boolean temperado;
    /** Fornecedor do material (HU-21); nulo significa "Sem fornecedor". */
    private Long fornecedorId;
    /** Só leitura: nome e situação do fornecedor vinculado, vindos da consulta. */
    private String fornecedorNome;
    private Boolean fornecedorAtivo;
}
