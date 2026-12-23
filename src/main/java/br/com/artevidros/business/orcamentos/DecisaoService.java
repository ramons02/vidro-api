package br.com.artevidros.business.orcamentos;

import br.com.artevidros.business.propostas.assinatura.IAssinaturaService;
import br.com.artevidros.core.exceptions.HttpException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Aprovar e recusar (HU-15): única transição a partir de Enviado, idempotente e registrada com data e usuário. */
@Service
public class DecisaoService implements IDecisaoService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_SOMENTE_ENVIADO = "Só orçamento Enviado pode ser aprovado ou recusado.";
    static final String MSG_ASSINADO = "Orçamento assinado não pode ser recusado.";

    private final IOrcamentoRepository repository;
    private final IOrcamentoListagemRepository listagem;
    private final IAssinaturaService assinaturas;

    public DecisaoService(IOrcamentoRepository repository, IOrcamentoListagemRepository listagem,
            IAssinaturaService assinaturas) {
        this.repository = repository;
        this.listagem = listagem;
        this.assinaturas = assinaturas;
    }

    @Override
    @Transactional
    public OrcamentoResumoDTO aprovar(Long orcamentoId, Long usuarioId) {
        return decidir(orcamentoId, usuarioId, StatusOrcamento.APROVADO);
    }

    @Override
    @Transactional
    public OrcamentoResumoDTO recusar(Long orcamentoId, Long usuarioId) {
        return decidir(orcamentoId, usuarioId, StatusOrcamento.RECUSADO);
    }

    private OrcamentoResumoDTO decidir(Long id, Long usuarioId, StatusOrcamento decisao) {
        OrcamentoModel o = repository.buscarPorIdTravando(id)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (o.getStatus() == decisao) {
            return resumo(id);
        }
        if (o.getStatus() != StatusOrcamento.ENVIADO) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_SOMENTE_ENVIADO);
        }
        if (decisao == StatusOrcamento.RECUSADO && assinaturas.existePara(id)) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_ASSINADO);
        }
        repository.registrarDecisao(id, decisao, usuarioId);
        return resumo(id);
    }

    private OrcamentoResumoDTO resumo(Long id) {
        return OrcamentoResumoMapper.paraDto(listagem.buscarResumo(id)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO)));
    }
}
