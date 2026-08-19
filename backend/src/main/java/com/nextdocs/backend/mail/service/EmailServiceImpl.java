package com.nextdocs.backend.mail.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j // 👈 Ajout de cette annotation pour que "log" soit reconnu
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    public EmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);

        log.info("📧 Tentative d'envoi d'email à {}", to);
        try {
            mailSender.send(message);
            log.info("✅ Email envoyé avec succès à {}", to);
        } catch (Exception e) {
            log.error("❌ Échec de l'envoi d'email à {}", to, e);
            throw new RuntimeException("Erreur d'envoi d'email", e);
        }
    }

    @Override
    public void sendWelcomeEmail(
            String to,
            String firstName,
            String password
    ) {

        String subject = "Bienvenue sur NextDocs";

        String body = """
            Bonjour %s,

            Votre compte NextDocs a été créé avec succès.

            Voici vos identifiants :

            Email : %s

            Mot de passe : %s

            Nous vous recommandons de modifier votre mot de passe après votre première connexion.

            Cordialement,

            L'équipe NextDocs
            """
                .formatted(firstName, to, password);

        sendEmail(to, subject, body);

    }
}