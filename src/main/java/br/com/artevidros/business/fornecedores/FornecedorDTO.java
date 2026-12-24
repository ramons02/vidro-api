package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.dtos.BaseDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Fornecedor como a tela o enxerga. Telefone e WhatsApp trafegam só com dígitos; o formatado é de exibição. */
@Getter
@Setter
public class FornecedorDTO extends BaseDTO {
    private String nome;
    private String telefone;
    private String whatsapp;
    private String telefoneFormatado;
    private String whatsappFormatado;
    /** Só nas listas (LGPD, HU-32 FR-007): o contato completo fica no detalhe. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String telefoneMascarado;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String whatsappMascarado;
    private List<CategoriaFornecedor> categorias;
    private String descricao;
    private int prazoMedioDias;
    private OffsetDateTime dataHoraCriacao;
    private boolean emUso;
    /** Só na resposta da correção: quantos documentos já emitidos ao fornecedor não mudam (HU-32, FR-019). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer documentosJaEmitidos;
}
