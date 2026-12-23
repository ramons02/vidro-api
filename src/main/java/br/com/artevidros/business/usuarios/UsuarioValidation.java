package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.validations.GenericValidation;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class UsuarioValidation extends GenericValidation<UsuarioModel> implements IUsuarioValidation {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}");

    @Override
    public void validar(UsuarioModel usuario) {
        naoVazio(usuario.getNome(), "Nome");
        naoVazio(usuario.getEmail(), "E-mail");
        validarEmail(usuario.getEmail());
        naoVazio(usuario.getSenhaHash(), "Senha");
    }

    @Override
    public List<ErroCampo> validarNovoAdministrador(String nome, String email, String senhaProvisoria) {
        List<ErroCampo> erros = new ArrayList<>();
        String n = nome == null ? "" : nome.trim();
        if (n.isEmpty()) {
            erros.add(new ErroCampo("nome", "Informe o nome."));
        } else if (n.length() > 120) {
            erros.add(new ErroCampo("nome", "O nome deve ter no máximo 120 caracteres."));
        }
        String e = UsuarioService.normalizarEmail(email);
        if (e == null || e.length() > 254 || !EMAIL.matcher(e).matches()) {
            erros.add(new ErroCampo("email", "Informe um e-mail válido."));
        }
        int tamanho = senhaProvisoria == null ? 0 : senhaProvisoria.length();
        if (tamanho < 8) {
            erros.add(new ErroCampo("senhaProvisoria", "A senha provisória deve ter pelo menos 8 caracteres."));
        } else if (tamanho > SenhaPolitica.MAXIMO) {
            erros.add(new ErroCampo("senhaProvisoria", "A senha provisória deve ter no máximo 128 caracteres."));
        }
        return erros;
    }
}
