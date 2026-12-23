package br.com.artevidros.business.materiais;

import br.com.artevidros.core.dtos.BaseDTO;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Material como a tela o enxerga. O preço trafega como texto decimal com ponto (por exemplo "380.00"). */
@Getter
@Setter
public class MaterialDTO extends BaseDTO {
    private String nome;
    private CategoriaMaterial categoria;
    private UnidadeMaterial unidade;
    private String preco;
    private OffsetDateTime precoAtualizadoEm;
    private boolean emUso;
    private Integer espessuraMm;
    private boolean temperado;
    private Long fornecedorId;
    private String fornecedorNome;
    private Boolean fornecedorAtivo;
}
