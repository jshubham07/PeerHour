package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.StartEmailVerificationUseCase;
import com.peerhour.auth.application.port.out.VerificationChallengePort;
import com.peerhour.auth.application.port.out.VerificationCodePort;
import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.domain.exception.EmailDeliveryFailedException;
import com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException;
import com.peerhour.auth.domain.exception.VerificationResendTooSoonException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class StartEmailVerificationService implements StartEmailVerificationUseCase {

    public static final String PURPOSE = "EMAIL_VERIFICATION";

    private final VerificationChallengePort challenges;
    private final VerificationCodePort codes;
    private final VerificationEmailPort email;
    private final Clock clock;
    private final Duration lifetime;
    private final Duration resendCooldown;

    public StartEmailVerificationService(
            VerificationChallengePort challenges,
            VerificationCodePort codes,
            VerificationEmailPort email,
            Clock clock,
            @Value("${peerhour.auth.verification.lifetime:PT10M}") Duration lifetime,
            @Value("${peerhour.auth.verification.resend-cooldown:PT1M}") Duration resendCooldown) {
        this.challenges = challenges;
        this.codes = codes;
        this.email = email;
        this.clock = clock;
        this.lifetime = lifetime;
        this.resendCooldown = resendCooldown;
    }

    @Override
    public void start(String accountId, String emailAddress, String displayName) {
        if (!email.isConfigured()) {
            throw new EmailDeliveryUnavailableException();
        }
        Instant now = clock.instant();
        Instant lastSentAt = challenges.mostRecentCreatedAt(accountId, PURPOSE).orElse(null);
        if (lastSentAt != null && lastSentAt.plus(resendCooldown).isAfter(now)) {
            throw new VerificationResendTooSoonException();
        }

        String code = codes.generate();
        challenges.replaceActive(accountId, PURPOSE, codes.hash(accountId, code), now, now.plus(lifetime));
        try {
            email.sendVerificationCode(emailAddress, displayName, code, lifetime);
        } catch (RuntimeException deliveryFailure) {
            challenges.invalidateActive(accountId, PURPOSE, clock.instant());
            throw new EmailDeliveryFailedException();
        }
    }
}
