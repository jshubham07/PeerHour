package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.VerifyEmailUseCase;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.VerificationChallengePort;
import com.peerhour.auth.application.port.out.VerificationCodePort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.exception.InvalidVerificationCodeException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;

@Service
public class VerifyEmailService implements VerifyEmailUseCase {

    private final MemberAccountRepositoryPort accounts;
    private final VerificationChallengePort challenges;
    private final VerificationCodePort codes;
    private final Clock clock;
    private final int maximumAttempts;

    public VerifyEmailService(
            MemberAccountRepositoryPort accounts,
            VerificationChallengePort challenges,
            VerificationCodePort codes,
            Clock clock,
            @Value("${peerhour.auth.verification.maximum-attempts:5}") int maximumAttempts) {
        this.accounts = accounts;
        this.challenges = challenges;
        this.codes = codes;
        this.clock = clock;
        this.maximumAttempts = maximumAttempts;
    }

    @Override
    @Transactional(noRollbackFor = InvalidVerificationCodeException.class)
    public void verify(String email, String code) {
        var account = accounts.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(InvalidVerificationCodeException::new);
        if (account.status() != AccountStatus.PENDING_EMAIL_VERIFICATION) {
            throw new InvalidVerificationCodeException();
        }

        var now = clock.instant();
        String codeHash = codes.hash(account.id(), code);
        boolean consumed = challenges.consume(
                account.id(), StartEmailVerificationService.PURPOSE, codeHash, now, maximumAttempts);
        if (!consumed) {
            challenges.recordFailedAttempt(
                    account.id(), StartEmailVerificationService.PURPOSE, now, maximumAttempts);
            throw new InvalidVerificationCodeException();
        }
        accounts.save(account.verifyEmail(now));
    }
}
