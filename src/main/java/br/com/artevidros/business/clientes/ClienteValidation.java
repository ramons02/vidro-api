package br.com.artevidros.business.clientes;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.validations.GenericValidation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class ClienteValidation extends GenericValidation<ClienteModel> implements IClienteValidation {
    static final int NOME_MAX = 120;
    static final int ENDERECO_MAX = 200;
    static final int CIDADE_MAX = 80;
    static final int EMAIL_MAX = 254;
    static final int NUMERO_MAX = 10;
    static final int BAIRRO_MAX = 80;
    public static final Set<String> UFS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG",
            "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");
    private static final Pattern CEP = Pattern.compile("[0-9]{8}");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}");
    private static final Pattern TELEFONE_DIGITADO = Pattern.compile("[0-9\\s().+-]*");

    /** Última barreira sobre o modelo já normalizado. */
    @Override
    public void validar(ClienteModel c) {
        List<ErroCampo> erros = validarCampos(new ClienteRequest(c.getNome(), c.getTelefone(), c.getEmail(),
                c.getEndereco(), c.getCidade(), c.getIdLocal() == null ? null : c.getIdLocal().toString(),
                c.getDocumento(), c.getNumero(), c.getBairro(), c.getUf(), c.getCep()), true);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }

    @Override
    public List<ErroCampo> validarRequest(ClienteRequest req, boolean cadastro) {
        return validarCampos(req, cadastro);
    }

    private List<ErroCampo> validarCampos(ClienteRequest req, boolean comIdLocal) {
        String nome = req.nome();
        String telefone = req.telefone();
        String email = req.email();
        String endereco = req.endereco();
        String cidade = req.cidade();
        String idLocal = comIdLocal ? req.idLocal() : null;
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
        validarFiscais(req, erros);
        return erros;
    }

    /** Mensagens fixas: o valor digitado nunca volta no erro nem vai para o log (LGPD). */
    private static void validarFiscais(ClienteRequest req, List<ErroCampo> erros) {
        String doc = DocumentoFiscal.normalizar(req.documento());
        if (doc != null && !DocumentoFiscal.valido(doc)) {
            erros.add(new ErroCampo("documento", "CPF ou CNPJ inválido."));
        }
        String numero = NormalizacaoCliente.textoOpcional(req.numero());
        if (numero != null && numero.length() > NUMERO_MAX) {
            erros.add(new ErroCampo("numero", "O número deve ter no máximo 10 caracteres."));
        }
        String bairro = NormalizacaoCliente.textoOpcional(req.bairro());
        if (bairro != null && bairro.length() > BAIRRO_MAX) {
            erros.add(new ErroCampo("bairro", "O bairro deve ter no máximo 80 caracteres."));
        }
        String uf = NormalizacaoCliente.uf(req.uf());
        if (uf != null && !UFS.contains(uf)) {
            erros.add(new ErroCampo("uf", "Informe uma UF válida."));
        }
        String cep = NormalizacaoCliente.cep(req.cep());
        if (cep != null && !CEP.matcher(cep).matches()) {
            erros.add(new ErroCampo("cep", "O CEP deve ter 8 números."));
        }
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
