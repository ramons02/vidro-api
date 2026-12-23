package br.com.artevidros.business.contratos.fonte;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Lê o orçamento (HU-11 e HU-15) e o cliente (HU-05). Se o formato deles mudar, só esta classe muda. */
@Component
public class OrcamentoDocumentoAdaptador implements OrcamentoDocumentoConsulta {
    private final IOrcamentoRepository orcamentos;
    private final IClienteRepository clientes;

    public OrcamentoDocumentoAdaptador(IOrcamentoRepository orcamentos, IClienteRepository clientes) {
        this.orcamentos = orcamentos;
        this.clientes = clientes;
    }

    @Override
    public Optional<Dados> buscar(long orcamentoId) {
        return orcamentos.buscarPorId(orcamentoId).map(o -> {
            ClienteModel c = clientes.buscarPorId(o.getClienteId()).orElse(null);
            String nome = c != null ? c.getNome() : o.getClienteNome();
            return new Dados(o.getId(), String.format("%04d", o.getNumero()), o.getStatus(), o.getValorTotal(),
                    o.getDescricao(), nome, c == null ? null : c.getTelefone());
        });
    }
}
