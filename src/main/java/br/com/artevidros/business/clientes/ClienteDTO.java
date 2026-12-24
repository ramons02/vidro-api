package br.com.artevidros.business.clientes;

import br.com.artevidros.core.dtos.BaseDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClienteDTO extends BaseDTO {
    private String nome;
    /** Completos só no detalhe e na gravação; as listas trazem só as versões mascaradas (LGPD, HU-32 FR-007). */
    private String telefone;
    private String email;
    private String endereco;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String telefoneMascarado;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String emailMascarado;
    private String cidade;
    /** O número completo sai só em {@code GET /api/clientes/{id}/documento}; o detalhe traz a versão mascarada. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String documentoMascarado;
    private String tipoDocumento;
    private String numero;
    private String bairro;
    private String uf;
    private String cep;
    private UUID idLocal;
    /** Só na resposta da correção: quantos contratos, recibos e propostas assinadas já emitidos não mudam (FR-019). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer documentosJaEmitidos;
}
