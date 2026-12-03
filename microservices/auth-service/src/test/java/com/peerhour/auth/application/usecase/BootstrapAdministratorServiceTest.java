package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.out.AdminBootstrapCredentialPort;
import com.peerhour.auth.application.port.out.AdminBootstrapPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.exception.AdminBootstrapClosedException;
import com.peerhour.auth.domain.exception.AdminBootstrapUnavailableException;
import com.peerhour.auth.domain.exception.InvalidAdminBootstrapTokenException;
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
class BootstrapAdministratorServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Mock
    private AdminBootstrapCredentialPort credentials;
    @Mock
    private AdminBootstrapPort bootstrap;
    @Mock
    private PasswordHashPort passwordHashes;

    private BootstrapAdministratorService service;

    @BeforeEach
    void setUp() {
        service = new BootstrapAdministratorService(
                credentials, bootstrap, passwordHashes, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createsTheFirstActiveAdminOnlyAfterTheConfiguredTokenMatches() {
        when(credentials.isConfigured()).thenReturn(true);
        when(credentials.matches("valid-token" )).thenReturn(true);
        when(passwordHashes.hash("a-long-admin-passphrase")).thenReturn("bcrypt-hash");
        when(bootstrap.createFirstAdministrator(any(MemberAccount.class))).thenReturn(true);

        MemberAccount administrator = service.bootstrap(
                "valid-token", " ADMIN@EXAMPLE.COM ", "Ada Admin", "a-long-admin-passphrase");

        assertEquals("admin@example.com", administrator.email());
        assertEquals(Set.of(Role.ADMIN), administrator.roles());
        assertEquals(AccountStatus.ACTIVE, administrator.status());
        assertEquals("bcrypt-hash", administrator.passwordHash());
        assertEquals(NOW, administrator.createdAt());
        verify(bootstrap).createFirstAdministrator(administrator);
        verify(passwordHashes).hash("a-long-admin-passphrase");
    }

    @Test
    void failsClosedWhenBootstrapCredentialIsNotConfigured() {
        when(credentials.isConfigured()).thenReturn(false);

        assertThrows(AdminBootstrapUnavailableException.class,
                () -> service.bootstrap("token", "admin@example.com", "Ada Admin", "a-long-admin-passphrase"));

        verify(bootstrap, never()).createFirstAdministrator(any());
        verify(passwordHashes, never()).hash(any());
    }

    @Test
    void rejectsAnIncorrectTokenBeforeHashingOrWritingTheAccount() {
        when(credentials.isConfigured()).thenReturn(true);
        when(credentials.matches("wrong-token")).thenReturn(false);

        assertThrows(InvalidAdminBootstrapTokenException.class,
                () -> service.bootstrap("wrong-token", "admin@example.com", "Ada Admin", "a-long-admin-passphrase"));

        verify(bootstrap, never()).createFirstAdministrator(any());
        verify(passwordHashes, never()).hash(any());
    }

    @Test
    void closesBootstrapWhenTheAtomicStoreGuardHasAlreadyBeenClaimed() {
        when(credentials.isConfigured()).thenReturn(true);
        when(credentials.matches("valid-token")).thenReturn(true);
        when(passwordHashes.hash("a-long-admin-passphrase")).thenReturn("bcrypt-hash");
        when(bootstrap.createFirstAdministrator(any(MemberAccount.class))).thenReturn(false);

        assertThrows(AdminBootstrapClosedException.class,
                () -> service.bootstrap("valid-token", "admin@example.com", "Ada Admin", "a-long-admin-passphrase"));
    }
}
