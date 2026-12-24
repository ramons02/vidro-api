package br.com.artevidros.business.sincronizacao;

import java.time.Clock;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Apaga as respostas guardadas da sincronização com mais de 30 dias (LGPD, HU-32 D12). Roda uma vez por dia. */
@Component
@EnableScheduling
public class RetencaoSincronizacao {
    static final int DIAS = 30;
    private static final Logger LOG = LoggerFactory.getLogger(RetencaoSincronizacao.class);

    private final IOperacaoSincronizadaRepository repository;
    private final Clock clock;

    public RetencaoSincronizacao(IOperacaoSincronizadaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void aplicar() {
        int apagadas = apagarVencidas();
        LOG.info("Retenção da sincronização: {} operações apagadas.", apagadas);
    }

    /** Apaga o que passou de 30 dias e devolve a quantidade. */
    public int apagarVencidas() {
        return repository.apagarAnterioresA(OffsetDateTime.now(clock).minusDays(DIAS));
    }
}
