package br.com.artevidros.business.planocorte;

public interface IParametrosProducaoService {

    ParametrosProducaoDTO buscar();

    ParametrosProducaoDTO salvar(ParametrosProducaoRequest req);
}
