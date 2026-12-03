package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.VerificationChallengePort;
import com.peerhour.auth.application.port.out.VerificationCodePort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.exception.InvalidVerificationCodeException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerifyEmailServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final MemberAccount PENDING = new MemberAccount(
            "account-1", "person@example.com", "Sam Person", "password-hash", Set.of(Role.USER),
            AccountStatus.PENDING_EMAIL_VERIFICATION, NOW.minusSeconds(60), NOW.minusSeconds(60));

    @Mock
    private MemberAccountRepositoryPort accounts;
    @Mock
    private VerificationChallengePort challenges;
    @Mock
    private VerificationCodePort codes;

    private VerifyEmailService service;

    @BeforeEach
    void setUp() {
        service = new VerifyEmailService(
                accounts, challenges, codes, Clock.fixed(NOW, ZoneOffset.UTC), 5);
    }

    @Test
    void consumesAValidCodeAndActivatesThePendingAccount() {
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.of(PENDING));
        when(codes.hash("account-1", "123456")).thenReturn("hmac-hash");
        when(challenges.consume("account-1", StartEmailVerificationService.PURPOSE, "hmac-hash", NOW, 5))
                .thenReturn(true);
        when(accounts.save(any(MemberAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.verify(" PERSON@EXAMPLE.COM ", "123456");

        verify(accounts).save(org.mockito.ArgumentMatchers.argThat(account ->
                account.status() == AccountStatus.ACTIVE && account.updatedAt().equals(NOW)));
        verify(challenges, never()).recordFailedAttempt(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void recordsAFailedAttemptAndDoesNotActivateOnAnInvalidCode() {
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.of(PENDING));
        when(codes.hash("account-1", "000000")).thenReturn("wrong-hash");
        when(challenges.consume("account-1", StartEmailVerificationService.PURPOSE, "wrong-hash", NOW, 5))
                .thenReturn(false);

        assertThrows(InvalidVerificationCodeException.class,
                () -> service.verify("person@example.com", "000000"));

        verify(challenges).recordFailedAttempt("account-1", StartEmailVerificationService.PURPOSE, NOW, 5);
        verify(accounts, never()).save(any());
    }
}
