package com.nextdocs.backend.mail.service;

public interface EmailService {

    void sendEmail(
            String to,
            String subject,
            String body
    );

    void sendWelcomeEmail(
            String to,
            String firstName,
            String password
    );

}