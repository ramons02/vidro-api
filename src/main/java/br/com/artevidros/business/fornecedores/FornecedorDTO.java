package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.dtos.BaseDTO;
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
    private List<CategoriaFornecedor> categorias;
    private String descricao;
    private int prazoMedioDias;
    private OffsetDateTime dataHoraCriacao;
    private boolean emUso;
}
