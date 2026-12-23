package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface IUsuarioRepository extends IGenericRepository<UsuarioModel> {

    Optional<UsuarioModel> buscarPorEmail(String email);

    /** Soma uma falha de senha e devolve o total acumulado. */
    int somarFalha(Long id);

    /** Bloqueia o usuário até o instante informado e zera a contagem de falhas. */
    void bloquearAte(Long id, OffsetDateTime ate);

    void zerarFalhas(Long id);

    /** Todos os usuários (ativos e desativados), o logado primeiro e depois por data de criação. */
    List<UsuarioModel> listarParaGestao(Long logadoId);

    void definirAtivo(Long id, boolean ativo);

    /** Grava o novo hash e a situação provisória (com validade), e limpa falhas e bloqueio. */
    void definirSenha(Long id, String senhaHash, boolean provisoria, OffsetDateTime expiraEm);
}
