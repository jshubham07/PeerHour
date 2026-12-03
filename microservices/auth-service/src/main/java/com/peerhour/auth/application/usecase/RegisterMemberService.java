package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.RegisterMemberUseCase;
import com.peerhour.auth.application.port.in.StartEmailVerificationUseCase;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.domain.exception.EmailAlreadyRegisteredException;
import com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class RegisterMemberService implements RegisterMemberUseCase {

    private final MemberAccountRepositoryPort accounts;
    private final PasswordHashPort passwordHashes;
    private final VerificationEmailPort verificationEmail;
    private final StartEmailVerificationUseCase startEmailVerification;
    private final Clock clock;

    public RegisterMemberService(
            MemberAccountRepositoryPort accounts,
            PasswordHashPort passwordHashes,
            VerificationEmailPort verificationEmail,
            StartEmailVerificationUseCase startEmailVerification,
            Clock clock) {
        this.accounts = accounts;
        this.passwordHashes = passwordHashes;
        this.verificationEmail = verificationEmail;
        this.startEmailVerification = startEmailVerification;
        this.clock = clock;
    }

    @Override
    public MemberAccount register(String email, String displayName, String rawPassword) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (accounts.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }
        if (!verificationEmail.isConfigured()) {
            throw new EmailDeliveryUnavailableException();
        }
        Instant now = clock.instant();
        MemberAccount pendingUser = MemberAccount.pendingUser(
                UUID.randomUUID().toString(),
                normalizedEmail,
                displayName,
                passwordHashes.hash(rawPassword),
                now);
        MemberAccount saved = accounts.save(pendingUser);
        startEmailVerification.start(saved.id(), saved.email(), saved.displayName());
        return saved;
    }
}
