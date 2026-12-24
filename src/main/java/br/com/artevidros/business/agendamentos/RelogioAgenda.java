package br.com.artevidros.business.agendamentos;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

/** "Agora" e "hoje" no fuso da empresa (America/Sao_Paulo), sobre o relógio da aplicação; os testes o substituem. */
@Component
public class RelogioAgenda {
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final Clock clock;

    public RelogioAgenda(Clock clock) {
        this.clock = clock;
    }

    public LocalDateTime agora() {
        return LocalDateTime.now(clock.withZone(FUSO));
    }

    public LocalDate hoje() {
        return agora().toLocalDate();
    }
}
