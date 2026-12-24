package br.com.artevidros.business.clientes;

import br.com.artevidros.core.dtos.BaseDTO;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClienteDTO extends BaseDTO {
    private String nome;
    private String telefone;
    private String email;
    private String endereco;
    private String cidade;
    /** Só no detalhe e no retorno de gravação; a lista traz apenas {@code tipoDocumento} (HU-30, FR-004). */
    private String documento;
    private String tipoDocumento;
    private String numero;
    private String bairro;
    private String uf;
    private String cep;
    private UUID idLocal;
}
