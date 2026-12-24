package br.com.artevidros.business.clientes;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClienteModel extends BaseModel {
    private String nome;
    private String nomeBusca;
    private String telefone;
    private String email;
    private String endereco;
    private String cidade;
    /** Dados fiscais (HU-30): em claro no modelo, cifrados no banco. {@code documento} vem normalizado. */
    private String documento;
    private String numero;
    private String bairro;
    private String uf;
    private String cep;
    private UUID idLocal;
    private OffsetDateTime atualizadoEm;
}
