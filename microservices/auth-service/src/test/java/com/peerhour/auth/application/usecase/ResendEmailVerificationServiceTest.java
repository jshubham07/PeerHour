package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.StartEmailVerificationUseCase;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResendEmailVerificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Mock
    private MemberAccountRepositoryPort accounts;
    @Mock
    private StartEmailVerificationUseCase startVerification;
    @Mock
    private VerificationEmailPort email;

    private ResendEmailVerificationService service;

    @BeforeEach
    void setUp() {
        service = new ResendEmailVerificationService(accounts, startVerification, email);
        when(email.isConfigured()).thenReturn(true);
    }

    @Test
    void silentlyIgnoresUnknownEmailToAvoidAccountEnumeration() {
        when(accounts.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        service.resend("MISSING@example.com");

        verify(startVerification, never()).start(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void sendsOnlyForAnExistingPendingUser() {
        MemberAccount pending = account(AccountStatus.PENDING_EMAIL_VERIFICATION);
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.of(pending));

        service.resend("person@example.com");

        verify(startVerification).start("account-1", "person@example.com", "Sam Person");
    }

    @Test
    void silentlyIgnoresAlreadyActiveAccounts() {
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.of(account(AccountStatus.ACTIVE)));

        service.resend("person@example.com");

        verify(startVerification, never()).start(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    private MemberAccount account(AccountStatus status) {
        return new MemberAccount("account-1", "person@example.com", "Sam Person", "password-hash",
                Set.of(Role.USER), status, NOW, NOW);
    }
}
