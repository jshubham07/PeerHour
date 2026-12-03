package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.ResendEmailVerificationUseCase;
import com.peerhour.auth.application.port.in.StartEmailVerificationUseCase;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ResendEmailVerificationService implements ResendEmailVerificationUseCase {

    private final MemberAccountRepositoryPort accounts;
    private final StartEmailVerificationUseCase startVerification;
    private final VerificationEmailPort email;

    public ResendEmailVerificationService(
            MemberAccountRepositoryPort accounts,
            StartEmailVerificationUseCase startVerification,
            VerificationEmailPort email) {
        this.accounts = accounts;
        this.startVerification = startVerification;
        this.email = email;
    }

    @Override
    public void resend(String emailAddress) {
        if (!email.isConfigured()) {
            throw new EmailDeliveryUnavailableException();
        }
        accounts.findByEmail(emailAddress.trim().toLowerCase(Locale.ROOT))
                .filter(account -> account.status() == AccountStatus.PENDING_EMAIL_VERIFICATION)
                .ifPresent(account -> startVerification.start(account.id(), account.email(), account.displayName()));
    }
}
