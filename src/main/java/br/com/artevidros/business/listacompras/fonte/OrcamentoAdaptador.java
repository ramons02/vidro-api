package br.com.artevidros.business.listacompras.fonte;

import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Lê número e situação do orçamento (HU-15). */
@Component
public class OrcamentoAdaptador implements OrcamentoConsulta {
    private final IOrcamentoRepository orcamentos;

    public OrcamentoAdaptador(IOrcamentoRepository orcamentos) {
        this.orcamentos = orcamentos;
    }

    @Override
    public Optional<Resumo> buscar(long orcamentoId) {
        return orcamentos.buscarPorId(orcamentoId).map(o -> new Resumo(o.getId(), o.getNumero(), o.getStatus()));
    }
}
