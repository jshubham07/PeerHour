package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.application.port.in.StartEmailVerificationUseCase;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.exception.EmailAlreadyRegisteredException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterMemberServiceTest {

    @Mock
    private MemberAccountRepositoryPort accounts;

    @Mock
    private PasswordHashPort passwordHashes;

    @Mock
    private VerificationEmailPort verificationEmail;

    @Mock
    private StartEmailVerificationUseCase startEmailVerification;

    private RegisterMemberService service;

    @BeforeEach
    void setUp() {
        service = new RegisterMemberService(
                accounts,
                passwordHashes,
                verificationEmail,
                startEmailVerification,
                Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void registrationAlwaysCreatesAnUnprivilegedUserAndNormalizesEmail() {
        when(accounts.existsByEmail("person@example.com")).thenReturn(false);
        when(verificationEmail.isConfigured()).thenReturn(true);
        when(passwordHashes.hash("a-long-passphrase" )).thenReturn("bcrypt-hash");
        when(accounts.save(any(MemberAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MemberAccount created = service.register(" Person@Example.com ", "  Sam Person  ", "a-long-passphrase");

        assertEquals("person@example.com", created.email());
        assertEquals("Sam Person", created.displayName());
        assertEquals(Set.of(Role.USER), created.roles());
        assertEquals(AccountStatus.PENDING_EMAIL_VERIFICATION, created.status());
        assertEquals("bcrypt-hash", created.passwordHash());
        verify(passwordHashes).hash("a-long-passphrase");
        verify(startEmailVerification).start(created.id(), "person@example.com", "Sam Person");
    }

    @Test
    void registrationRejectsAnExistingEmailBeforeHashingOrSaving() {
        when(accounts.existsByEmail("person@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> service.register("PERSON@example.com", "Sam Person", "a-long-passphrase"));

        verify(passwordHashes, never()).hash(any());
        verify(accounts, never()).save(any());
        verify(startEmailVerification, never()).start(any(), any(), any());
    }

    @Test
    void registrationDoesNotCreateAnAccountWhenVerificationEmailIsUnconfigured() {
        when(accounts.existsByEmail("person@example.com")).thenReturn(false);
        when(verificationEmail.isConfigured()).thenReturn(false);

        assertThrows(com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException.class,
                () -> service.register("person@example.com", "Sam Person", "a-long-passphrase"));

        verify(passwordHashes, never()).hash(any());
        verify(accounts, never()).save(any());
        verify(startEmailVerification, never()).start(any(), any(), any());
    }
}
