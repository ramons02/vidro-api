package br.com.artevidros.business.auth;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** Envia por SMTP. Sem {@code SMTP_HOST} configurado não envia nada e apenas registra o fato (sem dados do usuário). */
@Component
public class EnviadorEmailSmtp implements EnviadorEmail {
    private static final Logger LOG = LoggerFactory.getLogger(EnviadorEmailSmtp.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String host;
    private final String remetente;

    public EnviadorEmailSmtp(ObjectProvider<JavaMailSender> sender, @Value("${spring.mail.host:}") String host,
            @Value("${app.mail.remetente:}") String remetente) {
        this.sender = sender;
        this.host = host;
        this.remetente = remetente;
    }

    @Override
    public void enviar(MensagemEmail mensagem) {
        JavaMailSender mail = sender.getIfAvailable();
        if (mail == null || host == null || host.isBlank()) {
            LOG.warn("SMTP não configurado: e-mail não enviado");
            return;
        }
        try {
            MimeMessage mime = mail.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(mime, true, "UTF-8");
            if (remetente != null && !remetente.isBlank()) {
                h.setFrom(remetente);
            }
            h.setTo(mensagem.para());
            h.setSubject(mensagem.assunto());
            h.setText(mensagem.texto(), mensagem.html());
            mail.send(mime);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao enviar e-mail (" + e.getClass().getSimpleName() + ")");
        }
    }
}
