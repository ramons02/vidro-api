package br.com.artevidros.auth;

import br.com.artevidros.business.auth.EnviadorEmail;
import br.com.artevidros.business.auth.MensagemEmail;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/** Duplo de teste: guarda as mensagens em memória e nunca envia e-mail de verdade. */
@Component
@Primary
public class EnviadorEmailFake implements EnviadorEmail {
    public final List<MensagemEmail> enviadas = new CopyOnWriteArrayList<>();
    public volatile long atrasoMs;
    public volatile boolean falhar;

    public void limpar() {
        enviadas.clear();
        atrasoMs = 0;
        falhar = false;
    }

    @Override
    public void enviar(MensagemEmail mensagem) {
        if (atrasoMs > 0) {
            try {
                Thread.sleep(atrasoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (falhar) {
            throw new IllegalStateException("falha simulada de SMTP");
        }
        enviadas.add(mensagem);
    }
}
