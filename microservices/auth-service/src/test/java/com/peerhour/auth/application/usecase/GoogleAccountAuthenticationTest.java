package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.dto.GoogleIdentity;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.exception.EmailAlreadyRegisteredException;
import com.peerhour.auth.domain.exception.GoogleAccountConflictException;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleAccountAuthenticationTest {
    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");
    private static final GoogleIdentity GOOGLE = new GoogleIdentity("google-subject-1", "member@example.com", "Peer Member");

    @Mock private MemberAccountRepositoryPort accounts;
    @Mock private PasswordHashPort passwordHashes;

    private AuthenticateGoogleMemberService authenticateGoogle;

    @BeforeEach
    void setUp() {
        authenticateGoogle = new AuthenticateGoogleMemberService(
                accounts, passwordHashes, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void newGoogleIdentityCreatesAnActiveUserAndNeverAnAdministrator() {
        when(accounts.findByGoogleSubject(GOOGLE.subject())).thenReturn(Optional.empty());
        when(accounts.findByEmail(GOOGLE.email())).thenReturn(Optional.empty());
        when(passwordHashes.hash(anyString())).thenReturn("unusable-random-password-hash");
        when(accounts.save(any(MemberAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MemberAccount created = authenticateGoogle.authenticate(GOOGLE);

        assertEquals(AccountStatus.ACTIVE, created.status());
        assertEquals(Set.of(Role.USER), created.roles());
        assertEquals(GOOGLE.subject(), created.googleSubject());
        assertEquals(GOOGLE.email(), created.email());
        verify(passwordHashes).hash(anyString());
    }

    @Test
    void existingGoogleSubjectResolvesOnlyItsLinkedActiveAccount() {
        MemberAccount existing = activeAccount("account-1", GOOGLE.email(), GOOGLE.subject());
        when(accounts.findByGoogleSubject(GOOGLE.subject())).thenReturn(Optional.of(existing));

        assertSame(existing, authenticateGoogle.authenticate(GOOGLE));
        verify(accounts, never()).findByEmail(anyString());
        verify(accounts, never()).save(any());
    }

    @Test
    void matchingEmailNeverAutomaticallyMergesAnExistingPeerHourAccount() {
        when(accounts.findByGoogleSubject(GOOGLE.subject())).thenReturn(Optional.empty());
        when(accounts.findByEmail(GOOGLE.email())).thenReturn(Optional.of(activeAccount("existing", GOOGLE.email(), null)));

        assertThrows(GoogleAccountConflictException.class, () -> authenticateGoogle.authenticate(GOOGLE));
        verify(accounts, never()).save(any());
        verifyNoInteractions(passwordHashes);
    }

    @Test
    void concurrentEmailCollisionDoesNotMergeIntoAnUnrelatedPeerHourAccount() {
        when(accounts.findByGoogleSubject(GOOGLE.subject())).thenReturn(Optional.empty());
        when(accounts.findByEmail(GOOGLE.email())).thenReturn(Optional.empty());
        when(passwordHashes.hash(anyString())).thenReturn("unusable-random-password-hash");
        when(accounts.save(any(MemberAccount.class))).thenThrow(new EmailAlreadyRegisteredException());

        assertThrows(GoogleAccountConflictException.class, () -> authenticateGoogle.authenticate(GOOGLE));
    }

    @Test
    void suspendedAccountCannotAuthenticateByItsPreviouslyLinkedGoogleSubject() {
        MemberAccount suspended = new MemberAccount("account-1", GOOGLE.email(), "Peer Member", "stored-hash",
                Set.of(Role.USER), AccountStatus.SUSPENDED, NOW, NOW, GOOGLE.subject());
        when(accounts.findByGoogleSubject(GOOGLE.subject())).thenReturn(Optional.of(suspended));

        assertThrows(GoogleAccountConflictException.class, () -> authenticateGoogle.authenticate(GOOGLE));
        verify(accounts, never()).findByEmail(anyString());
    }

    private static MemberAccount activeAccount(String id, String email, String subject) {
        return new MemberAccount(id, email, "Peer Member", "already-hashed", Set.of(Role.USER),
                AccountStatus.ACTIVE, NOW, NOW, subject);
    }
}
