package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.dtos.ErroCampo;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Regras de senha da constituição, reutilizadas pela troca, pela recuperação e pela gestão de usuários. */
public final class SenhaPolitica {
    public static final int MINIMO = 8;
    public static final int MAXIMO = 128;
    public static final String CAMPO_SENHA = "senhaNova";
    public static final String CAMPO_CONFIRMACAO = "confirmacao";

    private SenhaPolitica() {}

    /** Só as regras da própria senha: tamanho e composição. */
    public static List<ErroCampo> validarComposicao(String senha) {
        List<ErroCampo> erros = new ArrayList<>();
        String s = senha == null ? "" : senha;
        if (s.length() < MINIMO) {
            erros.add(new ErroCampo(CAMPO_SENHA, "A senha deve ter pelo menos 8 caracteres."));
        } else if (s.length() > MAXIMO) {
            erros.add(new ErroCampo(CAMPO_SENHA, "A senha deve ter no máximo 128 caracteres."));
        } else if (!temLetra(s) || !temNumero(s)) {
            erros.add(new ErroCampo(CAMPO_SENHA, "A senha deve ter ao menos 1 letra e 1 número."));
        }
        return erros;
    }

    /** Composição, diferença da senha atual (opcional) e confirmação. */
    public static List<ErroCampo> validar(String nova, String confirmacao, boolean igualAAtual) {
        List<ErroCampo> erros = validarComposicao(nova);
        if (igualAAtual) {
            erros.add(new ErroCampo(CAMPO_SENHA, "A nova senha deve ser diferente da senha provisória."));
        }
        if (!Objects.toString(nova, "").equals(Objects.toString(confirmacao, ""))) {
            erros.add(new ErroCampo(CAMPO_CONFIRMACAO, "A confirmação deve ser igual à nova senha."));
        }
        return erros;
    }

    private static boolean temLetra(String s) {
        return s.chars().anyMatch(Character::isLetter);
    }

    private static boolean temNumero(String s) {
        return s.chars().anyMatch(c -> c >= '0' && c <= '9');
    }
}
