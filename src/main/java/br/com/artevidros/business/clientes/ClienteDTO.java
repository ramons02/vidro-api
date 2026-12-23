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
    private UUID idLocal;
}
