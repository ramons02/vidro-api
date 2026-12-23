package br.com.artevidros.business.clientes;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface IClienteService extends IGenericService<ClienteDTO> {

    /** Resultado do cadastro: {@code criado} é falso quando o {@code idLocal} já existia (reenvio da fila). */
    record ResultadoCadastro(ClienteDTO cliente, boolean criado) {}

    /** Lista ordenada por nome; {@code busca} filtra por nome (sem acento nem caixa) e por telefone (só números). */
    List<ClienteDTO> buscar(String busca, boolean incluirDesativados);

    ResultadoCadastro cadastrar(ClienteRequest req);

    ClienteDTO atualizar(Long id, ClienteRequest req);

    ClienteDTO desativar(Long id);

    ClienteDTO reativar(Long id);

    /** Remoção definitiva; recusada (409) quando algum módulo informa vínculo. */
    void remover(Long id);

    /** Histórico montado por todas as {@link HistoricoClienteFonte} disponíveis, da data mais recente para a mais antiga. */
    List<HistoricoItemDTO> historico(Long id);
}
