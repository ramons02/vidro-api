package br.com.artevidros.business.clientes;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface IClienteService extends IGenericService<ClienteDTO> {

    /** Resultado do cadastro: {@code criado} é falso quando o {@code idLocal} já existia (reenvio da fila). */
    record ResultadoCadastro(ClienteDTO cliente, boolean criado) {}

    /** Lista ordenada por nome; {@code busca} filtra por trecho do nome (sem acento nem caixa) e por telefone, e-mail ou documento exatos. */
    List<ClienteDTO> buscar(String busca, boolean incluirDesativados);

    /** Documento completo (CPF ou CNPJ normalizado); só a rota própria, com no-store, o expõe (FR-007). */
    String documento(Long id);

    ResultadoCadastro cadastrar(ClienteRequest req);

    ClienteDTO atualizar(Long id, ClienteRequest req);

    ClienteDTO desativar(Long id);

    ClienteDTO reativar(Long id);

    /** Remoção definitiva; recusada (409) quando algum módulo informa vínculo. */
    void remover(Long id);

    /** Histórico montado por todas as {@link HistoricoClienteFonte} disponíveis, da data mais recente para a mais antiga. */
    List<HistoricoItemDTO> historico(Long id);
}
