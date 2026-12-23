package br.com.artevidros.business.cores;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CorAluminioService implements ICorAluminioService {
    private final ICorAluminioRepository repository;

    public CorAluminioService(ICorAluminioRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<CorAluminioDTO> listarAtivas() {
        return repository.listarAtivas().stream().map(c -> new CorAluminioDTO(c.getId(), c.getNome())).toList();
    }
}
