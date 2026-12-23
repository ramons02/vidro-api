package br.com.artevidros.business.planocorte;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Parâmetros de corte (HU-17): barra e perda de serra guardadas no banco, nunca fixas no código. */
@Service
public class ParametrosProducaoService implements IParametrosProducaoService {
    private final IParametrosProducaoRepository repository;
    private final ParametrosProducaoValidation validation;

    public ParametrosProducaoService(IParametrosProducaoRepository repository, ParametrosProducaoValidation validation) {
        this.repository = repository;
        this.validation = validation;
    }

    @Override
    public ParametrosProducaoDTO buscar() {
        return paraDto(repository.buscar());
    }

    @Override
    @Transactional
    public ParametrosProducaoDTO salvar(ParametrosProducaoRequest req) {
        ParametrosProducaoValidation.Dados d = validation.validar(req);
        return paraDto(repository.atualizar(d.comprimentoBarraCm(), d.perdaSerraCm()));
    }

    private static ParametrosProducaoDTO paraDto(ParametrosProducaoModel m) {
        return new ParametrosProducaoDTO(m.getComprimentoBarraCm().setScale(1).toPlainString(),
                m.getPerdaSerraCm().setScale(1).toPlainString());
    }
}
