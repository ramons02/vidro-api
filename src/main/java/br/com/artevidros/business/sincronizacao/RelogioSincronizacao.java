package br.com.artevidros.business.sincronizacao;

import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

/** "Agora" da sincronização, sobre o relógio da aplicação; os testes o substituem. */
@Component
public class RelogioSincronizacao {
    private final Clock clock;

    public RelogioSincronizacao(Clock clock) {
        this.clock = clock;
    }

    public OffsetDateTime agora() {
        return OffsetDateTime.now(clock);
    }
}
