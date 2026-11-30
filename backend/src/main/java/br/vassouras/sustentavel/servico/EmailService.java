package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Envio de e-mails transacionais. Em ambiente local o Docker Compose sobe o Mailpit (http://localhost:8025).
 * O conteúdo das mensagens (que pode conter links com tokens) nunca é gravado em log.
 */
@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final ObjectProvider<JavaMailSender> sender;
    private final AppProperties props;

    public EmailService(ObjectProvider<JavaMailSender> sender, AppProperties props) {
        this.sender = sender;
        this.props = props;
    }

    @Async
    public void enviar(String para, String assunto, String corpo) {
        JavaMailSender s = sender.getIfAvailable();
        if (!props.getMail().isHabilitado() || s == null) {
            log.info("Envio de e-mail desabilitado; mensagem '{}' para {} não foi enviada", assunto, mascarar(para));
            return;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(props.getMail().getRemetente());
            m.setTo(para);
            m.setSubject(assunto);
            m.setText(corpo);
            s.send(m);
        } catch (Exception e) {
            log.warn("Falha ao enviar e-mail '{}' para {}: {}", assunto, mascarar(para), e.getMessage());
        }
    }

    static String mascarar(String email) {
        if (email == null || !email.contains("@")) return "***";
        int i = email.indexOf('@');
        return email.charAt(0) + "***" + email.substring(i);
    }
}
