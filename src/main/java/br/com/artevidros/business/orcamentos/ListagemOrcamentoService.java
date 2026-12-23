package br.com.artevidros.business.orcamentos;

import br.com.artevidros.business.clientes.NormalizacaoCliente;
import br.com.artevidros.core.exceptions.HttpException;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Lista de orçamentos com filtro por status, busca por cliente ou número e paginação (HU-15). */
@Service
public class ListagemOrcamentoService implements IListagemOrcamentoService {
    static final String MSG_STATUS_INVALIDO = "Status inválido.";
    static final int TAMANHO_PADRAO = 20;
    static final int TAMANHO_MAXIMO = 100;
    private static final Pattern SO_DIGITOS = Pattern.compile("\\d{1,9}");

    private final IOrcamentoListagemRepository repository;

    public ListagemOrcamentoService(IOrcamentoListagemRepository repository) {
        this.repository = repository;
    }

    @Override
    public PaginaDTO<OrcamentoResumoDTO> listar(String status, String busca, Integer pagina, Integer tamanho) {
        StatusOrcamento filtro = status(status);
        int tam = tamanho == null || tamanho < 1 ? TAMANHO_PADRAO : Math.min(tamanho, TAMANHO_MAXIMO);
        int pag = pagina == null || pagina < 0 ? 0 : pagina;
        String termo = busca == null ? "" : busca.strip();
        String nome = termo.isEmpty() ? null : NormalizacaoCliente.paraBusca(termo);
        Integer numero = numero(termo);

        long total = repository.contar(filtro, nome, numero);
        List<OrcamentoResumoDTO> itens = repository.listar(filtro, nome, numero, tam, (int) Math.min((long) pag * tam, Integer.MAX_VALUE))
                .stream().map(OrcamentoResumoMapper::paraDto).toList();
        return new PaginaDTO<>(itens, pag, tam, total);
    }

    private static StatusOrcamento status(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return StatusOrcamento.valueOf(valor.strip());
        } catch (IllegalArgumentException e) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_STATUS_INVALIDO);
        }
    }

    /** Número procurado: sem {@code #} e espaços, só dígitos (zeros à esquerda não contam); senão nulo. */
    static Integer numero(String termo) {
        String limpo = termo.replace("#", "").replaceAll("\\s+", "");
        return SO_DIGITOS.matcher(limpo).matches() ? Integer.valueOf(limpo) : null;
    }
}
