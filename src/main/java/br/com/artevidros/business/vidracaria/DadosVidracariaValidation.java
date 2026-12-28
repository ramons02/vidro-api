package br.com.artevidros.business.vidracaria;

import br.com.artevidros.business.clientes.DocumentoFiscal;
import br.com.artevidros.business.clientes.NormalizacaoCliente;
import br.com.artevidros.business.clientes.ClienteValidation;
import br.com.artevidros.core.dtos.ErroCampo;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Valida e normaliza os dados da vidraçaria. As mensagens nunca repetem o valor digitado (LGPD). */
@Component
public class DadosVidracariaValidation {
    static final int MAX_CONTATO_PRIVACIDADE = 120;
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}");
    private static final Pattern CEP = Pattern.compile("[0-9]{8}");
    private static final Pattern TELEFONE_DIGITADO = Pattern.compile("[0-9\\s().+-]*");

    /** Normaliza o pedido num modelo e acumula os erros por campo. */
    public List<ErroCampo> validar(DadosVidracariaRequest r, DadosVidracariaModel saida) {
        List<ErroCampo> erros = new ArrayList<>();
        String nome = NormalizacaoCliente.nome(r.nome());
        if (nome.isEmpty()) {
            erros.add(new ErroCampo("nome", "Informe o nome da vidraçaria."));
        } else if (nome.length() > 120) {
            erros.add(new ErroCampo("nome", "O nome deve ter no máximo 120 caracteres."));
        }
        String cnpj = DocumentoFiscal.normalizar(r.cnpj());
        if (cnpj == null || !DocumentoFiscal.cnpjValido(cnpj)) {
            erros.add(new ErroCampo("cnpj", "CNPJ inválido."));
        }
        String logradouro = obrigatorio("logradouro", "Informe o logradouro.", 200, "O logradouro deve ter no máximo 200 caracteres.", r.logradouro(), erros);
        String numero = obrigatorio("numero", "Informe o número.", 10, "O número deve ter no máximo 10 caracteres.", r.numero(), erros);
        String bairro = obrigatorio("bairro", "Informe o bairro.", 80, "O bairro deve ter no máximo 80 caracteres.", r.bairro(), erros);
        String cidade = obrigatorio("cidade", "Informe a cidade.", 80, "A cidade deve ter no máximo 80 caracteres.", r.cidade(), erros);
        String uf = NormalizacaoCliente.uf(r.uf());
        if (uf == null || !ClienteValidation.UFS.contains(uf)) {
            erros.add(new ErroCampo("uf", "Informe uma UF válida."));
        }
        String cep = NormalizacaoCliente.cep(r.cep());
        if (cep == null || !CEP.matcher(cep).matches()) {
            erros.add(new ErroCampo("cep", "O CEP deve ter 8 números."));
        }
        String telefone = NormalizacaoCliente.telefone(r.telefone());
        if (r.telefone() == null || r.telefone().isBlank() || !TELEFONE_DIGITADO.matcher(r.telefone()).matches()
                || telefone == null || telefone.length() < 10 || telefone.length() > 11) {
            erros.add(new ErroCampo("telefone", "Informe um telefone com DDD, de 10 ou 11 números."));
        }
        String email = NormalizacaoCliente.email(r.email());
        if (email != null && (email.length() > 254 || !EMAIL.matcher(email).matches())) {
            erros.add(new ErroCampo("email", "Informe um e-mail válido."));
        }
        String contatoPrivacidade = NormalizacaoCliente.textoOpcional(r.contatoPrivacidade());
        if (contatoPrivacidade != null && (contatoPrivacidade.length() > MAX_CONTATO_PRIVACIDADE
                || contatoPrivacidade.codePoints().anyMatch(Character::isISOControl))) {
            erros.add(new ErroCampo("contatoPrivacidade",
                    "O contato de privacidade deve ter no máximo " + MAX_CONTATO_PRIVACIDADE + " caracteres, em uma linha."));
        }
        saida.setNome(nome);
        saida.setCnpj(cnpj);
        saida.setLogradouro(logradouro);
        saida.setNumero(numero);
        saida.setBairro(bairro);
        saida.setCidade(cidade);
        saida.setUf(uf);
        saida.setCep(cep);
        saida.setTelefone(telefone);
        saida.setEmail(email);
        saida.setContatoPrivacidade(contatoPrivacidade);
        return erros;
    }

    private static String obrigatorio(String campo, String msgVazio, int max, String msgMax, String valor,
            List<ErroCampo> erros) {
        String t = NormalizacaoCliente.textoOpcional(valor);
        if (t == null) {
            erros.add(new ErroCampo(campo, msgVazio));
        } else if (t.length() > max) {
            erros.add(new ErroCampo(campo, msgMax));
        }
        return t;
    }
}
