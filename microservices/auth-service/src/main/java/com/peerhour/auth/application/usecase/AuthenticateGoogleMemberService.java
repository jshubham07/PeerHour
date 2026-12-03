package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.dto.GoogleIdentity;
import com.peerhour.auth.application.port.in.AuthenticateGoogleMemberUseCase;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.exception.EmailAlreadyRegisteredException;
import com.peerhour.auth.domain.exception.GoogleAccountConflictException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.UUID;

@Service
public class AuthenticateGoogleMemberService implements AuthenticateGoogleMemberUseCase {

    private final MemberAccountRepositoryPort accounts;
    private final PasswordHashPort passwordHashes;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthenticateGoogleMemberService(MemberAccountRepositoryPort accounts, PasswordHashPort passwordHashes, Clock clock) {
        this.accounts = accounts;
        this.passwordHashes = passwordHashes;
        this.clock = clock;
    }

    @Override
    public MemberAccount authenticate(GoogleIdentity identity) {
        return accounts.findByGoogleSubject(identity.subject())
                .map(this::requireActive)
                .orElseGet(() -> createOrRejectExistingAccount(identity));
    }

    private MemberAccount createOrRejectExistingAccount(GoogleIdentity identity) {
        if (accounts.findByEmail(identity.email()).isPresent()) {
            throw new GoogleAccountConflictException();
        }
        byte[] randomPassword = new byte[32];
        secureRandom.nextBytes(randomPassword);
        String inaccessiblePasswordHash = passwordHashes.hash(Base64.getUrlEncoder().withoutPadding().encodeToString(randomPassword));
        java.util.Arrays.fill(randomPassword, (byte) 0);

        MemberAccount newAccount = MemberAccount.activeGoogleUser(
                UUID.randomUUID().toString(), identity.email(), identity.displayName(), inaccessiblePasswordHash,
                identity.subject(), clock.instant());
        try {
            return accounts.save(newAccount);
        } catch (EmailAlreadyRegisteredException concurrentRegistration) {
            return accounts.findByGoogleSubject(identity.subject())
                    .map(this::requireActive)
                    .orElseThrow(GoogleAccountConflictException::new);
        }
    }

    private MemberAccount requireActive(MemberAccount account) {
        if (account.status() != AccountStatus.ACTIVE) {
            throw new GoogleAccountConflictException();
        }
        return account;
    }
}
