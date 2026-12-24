package br.com.artevidros.business.privacidade;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Diariamente conclui as retenções legais vencidas: o que foi mantido para os documentos fiscais é anonimizado. */
@Component
public class RetencaoPrivacidade {
    private static final Logger LOG = LoggerFactory.getLogger(RetencaoPrivacidade.class);
    private final IPrivacidadeService service;

    public RetencaoPrivacidade(IPrivacidadeService service) {
        this.service = service;
    }

    @Scheduled(cron = "0 0 4 * * *")
    public void aplicar() {
        LOG.info("Retenção legal concluída para {} titulares.", service.concluirRetencoes());
    }
}
