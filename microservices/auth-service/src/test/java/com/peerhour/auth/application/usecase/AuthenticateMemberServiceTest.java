package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.exception.AccountNotAvailableException;
import com.peerhour.auth.domain.exception.InvalidCredentialsException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticateMemberServiceTest {

    @Mock
    private MemberAccountRepositoryPort accounts;

    @Mock
    private PasswordHashPort passwordHashes;

    private AuthenticateMemberService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticateMemberService(accounts, passwordHashes);
    }

    @Test
    void onlyAnActiveUserWithTheMatchingPasswordCanAuthenticate() {
        MemberAccount account = account(AccountStatus.ACTIVE);
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.of(account));
        when(passwordHashes.matches("a-long-passphrase", "stored-hash")).thenReturn(true);

        assertEquals(account, service.authenticate("PERSON@example.com", "a-long-passphrase"));
    }

    @Test
    void activeAdministratorCanAuthenticateWithNormalizedEmail() {
        MemberAccount administrator = new MemberAccount(
                "admin-1", "admin@example.com", "Ada Admin", "stored-hash", Set.of(Role.ADMIN),
                AccountStatus.ACTIVE, Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));
        when(accounts.findByEmail("admin@example.com")).thenReturn(Optional.of(administrator));
        when(passwordHashes.matches("a-long-passphrase", "stored-hash")).thenReturn(true);

        MemberAccount authenticated = service.authenticate(" ADMIN@Example.com ", "a-long-passphrase");

        assertEquals(administrator, authenticated);
        assertEquals(Set.of(Role.ADMIN), authenticated.roles());
        verify(passwordHashes).matches("a-long-passphrase", "stored-hash");
    }

    @Test
    void unknownEmailPerformsDummyPasswordVerificationAndReturnsGenericFailure() {
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticate("person@example.com", "a-long-passphrase"));

        verify(passwordHashes).performDummyMatch("a-long-passphrase");
        verify(passwordHashes, never()).matches("a-long-passphrase", "stored-hash");
    }

    @Test
    void pendingUsersCannotSignInBeforeEmailVerification() {
        when(accounts.findByEmail("person@example.com")).thenReturn(Optional.of(account(AccountStatus.PENDING_EMAIL_VERIFICATION)));
        when(passwordHashes.matches("a-long-passphrase", "stored-hash")).thenReturn(true);

        AccountNotAvailableException exception = assertThrows(AccountNotAvailableException.class,
                () -> service.authenticate("person@example.com", "a-long-passphrase"));

        assertEquals(AccountStatus.PENDING_EMAIL_VERIFICATION, exception.status());
    }

    private MemberAccount account(AccountStatus status) {
        Instant now = Instant.parse("2026-12-01T00:00:00Z");
        return new MemberAccount("account-1", "person@example.com", "Sam Person", "stored-hash",
                Set.of(Role.USER), status, now, now);
    }
}
