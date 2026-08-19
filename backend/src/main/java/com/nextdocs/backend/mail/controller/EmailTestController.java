package com.nextdocs.backend.mail.controller;

import com.nextdocs.backend.mail.service.EmailService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mail")
public class EmailTestController {

    private final EmailService emailService;

    public EmailTestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @GetMapping("/test")
    public String sendTestEmail(
            @RequestParam String to
    ) {

        emailService.sendWelcomeEmail(
                to,
                "Ahmed",
                "8hwyfHbD"
        );

        return "Email envoyé avec succès.";

    }

}