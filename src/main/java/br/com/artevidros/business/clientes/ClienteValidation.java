package br.com.artevidros.business.clientes;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.validations.GenericValidation;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class ClienteValidation extends GenericValidation<ClienteModel> implements IClienteValidation {
    static final int NOME_MAX = 120;
    static final int ENDERECO_MAX = 200;
    static final int CIDADE_MAX = 80;
    static final int EMAIL_MAX = 254;
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}");
    private static final Pattern TELEFONE_DIGITADO = Pattern.compile("[0-9\\s().+-]*");

    /** Última barreira sobre o modelo já normalizado. */
    @Override
    public void validar(ClienteModel c) {
        List<ErroCampo> erros = validarCampos(c.getNome(), c.getTelefone(), c.getEmail(), c.getEndereco(), c.getCidade(),
                c.getIdLocal() == null ? null : c.getIdLocal().toString());
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }

    @Override
    public List<ErroCampo> validarRequest(ClienteRequest req, boolean cadastro) {
        return validarCampos(req.nome(), req.telefone(), req.email(), req.endereco(), req.cidade(),
                cadastro ? req.idLocal() : null);
    }

    private List<ErroCampo> validarCampos(String nome, String telefone, String email, String endereco, String cidade,
            String idLocal) {
        List<ErroCampo> erros = new ArrayList<>();
        String n = NormalizacaoCliente.nome(nome);
        if (n.isEmpty()) {
            erros.add(new ErroCampo("nome", "Informe o nome do cliente."));
        } else if (n.length() > NOME_MAX) {
            erros.add(new ErroCampo("nome", "O nome deve ter no máximo 120 caracteres."));
        }
        if (telefone != null && !telefone.isBlank()) {
            String digitos = NormalizacaoCliente.telefone(telefone);
            if (!TELEFONE_DIGITADO.matcher(telefone).matches() || digitos == null
                    || digitos.length() < 10 || digitos.length() > 11) {
                erros.add(new ErroCampo("telefone", "Informe um telefone com DDD, de 10 ou 11 números."));
            }
        }
        String e = NormalizacaoCliente.email(email);
        if (e != null && (e.length() > EMAIL_MAX || !EMAIL.matcher(e).matches())) {
            erros.add(new ErroCampo("email", "Informe um e-mail válido."));
        }
        String end = NormalizacaoCliente.textoOpcional(endereco);
        if (end != null && end.length() > ENDERECO_MAX) {
            erros.add(new ErroCampo("endereco", "O endereço deve ter no máximo 200 caracteres."));
        }
        String cid = NormalizacaoCliente.textoOpcional(cidade);
        if (cid != null && cid.length() > CIDADE_MAX) {
            erros.add(new ErroCampo("cidade", "A cidade deve ter no máximo 80 caracteres."));
        }
        if (idLocal != null && !idLocal.isBlank() && !uuidValido(idLocal)) {
            erros.add(new ErroCampo("idLocal", "Identificador local inválido."));
        }
        return erros;
    }

    private static boolean uuidValido(String valor) {
        try {
            UUID.fromString(valor.trim());
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
