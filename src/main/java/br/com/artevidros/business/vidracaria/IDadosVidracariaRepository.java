package br.com.artevidros.business.vidracaria;

import java.util.Optional;

public interface IDadosVidracariaRepository {

    Optional<DadosVidracariaModel> buscar();

    /** Cria o registro único ou, se já existir, substitui os dados. */
    void salvar(DadosVidracariaModel dados);
}
