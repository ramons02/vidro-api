package br.com.artevidros.business.vidracaria;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Registro único da vidraçaria (HU-30). Em claro no modelo; cifrado por campo no banco (LGPD). */
@Getter
@Setter
public class DadosVidracariaModel extends BaseModel {
    private String nome;
    private String cnpj;
    private String logradouro;
    private String numero;
    private String bairro;
    private String cidade;
    private String uf;
    private String cep;
    private String telefone;
    private String email;
    private String contatoPrivacidade;
    private OffsetDateTime atualizadoEm;
}
