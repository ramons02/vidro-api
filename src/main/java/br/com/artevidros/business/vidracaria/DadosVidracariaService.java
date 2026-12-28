package br.com.artevidros.business.vidracaria;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DadosVidracariaService {
    private final IDadosVidracariaRepository repository;
    private final DadosVidracariaValidation validation;

    public DadosVidracariaService(IDadosVidracariaRepository repository, DadosVidracariaValidation validation) {
        this.repository = repository;
        this.validation = validation;
    }

    /** Vazio enquanto a vidraçaria não preencheu os dados. */
    public Optional<DadosVidracariaDTO> buscar() {
        return repository.buscar().map(DadosVidracariaService::dto);
    }

    public DadosVidracariaDTO salvar(DadosVidracariaRequest req) {
        DadosVidracariaModel d = new DadosVidracariaModel();
        List<ErroCampo> erros = validation.validar(req, d);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
        repository.salvar(d);
        return dto(repository.buscar().orElseThrow());
    }

    private static DadosVidracariaDTO dto(DadosVidracariaModel d) {
        return new DadosVidracariaDTO(d.getNome(), d.getCnpj(), d.getLogradouro(), d.getNumero(), d.getBairro(),
                d.getCidade(), d.getUf(), d.getCep(), d.getTelefone(), d.getEmail(), d.getContatoPrivacidade(),
                d.getAtualizadoEm());
    }
}
