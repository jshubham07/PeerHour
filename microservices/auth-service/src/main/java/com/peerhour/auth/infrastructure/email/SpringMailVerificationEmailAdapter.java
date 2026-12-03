package com.peerhour.auth.infrastructure.email;

import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.domain.exception.EmailDeliveryFailedException;
import com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class SpringMailVerificationEmailAdapter implements VerificationEmailPort {

    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String host;
    private final String from;
    private final String username;
    private final String password;
    private final boolean smtpAuth;

    public SpringMailVerificationEmailAdapter(
            ObjectProvider<JavaMailSender> mailSenders,
            @Value("${spring.mail.host:}") String host,
            @Value("${peerhour.mail.from:}") String from,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password,
            @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuth) {
        this.mailSenders = mailSenders;
        this.host = host;
        this.from = from;
        this.username = username;
        this.password = password;
        this.smtpAuth = smtpAuth;
    }

    @Override
    public boolean isConfigured() {
        return !host.isBlank()
                && !from.isBlank()
                && (!smtpAuth || (!username.isBlank() && !password.isBlank()))
                && mailSenders.getIfAvailable() != null;
    }

    @Override
    public void sendVerificationCode(String email, String displayName, String code, Duration lifetime) {
        if (!isConfigured()) {
            throw new EmailDeliveryUnavailableException();
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Verify your PeerHour email");
        message.setText("Hello " + displayName + ",\n\nYour PeerHour verification code is " + code
                + ". It expires in " + lifetime.toMinutes() + " minutes and can only be used once.\n\nIf you did not create this account, ignore this message.");
        try {
            mailSenders.getObject().send(message);
        } catch (RuntimeException deliveryFailure) {
            throw new EmailDeliveryFailedException();
        }
    }
}
