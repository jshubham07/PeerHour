package com.peerhour.auth.web.controller;

import com.peerhour.auth.application.dto.AuthenticationResult;
import com.peerhour.auth.application.port.in.BootstrapAdministratorUseCase;
import com.peerhour.auth.application.port.in.RegisterMemberUseCase;
import com.peerhour.auth.application.port.in.ResendEmailVerificationUseCase;
import com.peerhour.auth.application.port.in.VerifyEmailUseCase;
import com.peerhour.auth.application.usecase.LogoutMemberService;
import com.peerhour.auth.application.usecase.OpenMemberSessionService;
import com.peerhour.auth.application.usecase.RefreshMemberSessionService;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import com.peerhour.auth.web.dto.request.LoginRequest;
import com.peerhour.auth.web.dto.request.RegisterMemberRequest;
import com.peerhour.auth.web.dto.response.RegistrationResponse;
import com.peerhour.auth.web.cookie.BrowserSessionCookieFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerCookieTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Mock private RegisterMemberUseCase registerMember;
    @Mock private OpenMemberSessionService openSession;
    @Mock private RefreshMemberSessionService refreshSession;
    @Mock private LogoutMemberService logoutMember;
    @Mock private VerifyEmailUseCase verifyEmail;
    @Mock private ResendEmailVerificationUseCase resendEmailVerification;
    @Mock private BootstrapAdministratorUseCase bootstrapAdministrator;

    private AuthenticationController controller;
    private AuthenticationResult authenticationResult;

    @BeforeEach
    void setUp() {
        controller = new AuthenticationController(
                registerMember,
                openSession,
                refreshSession,
                logoutMember,
                verifyEmail,
                resendEmailVerification,
                bootstrapAdministrator,
                new BrowserSessionCookieFactory(false, Duration.ofHours(24), Clock.fixed(NOW, ZoneOffset.UTC)));
        MemberAccount administrator = MemberAccount.activeAdministrator(
                "admin-1", "admin@example.com", "Ada Admin", "bcrypt-hash", NOW);
        authenticationResult = new AuthenticationResult(
                administrator, "access-token-test-value", NOW.plusSeconds(300), "refresh-token-test-value");
    }

    @Test
    void loginSetsHttpOnlyAccessAndRefreshCookiesForTheBrowser() {
        when(openSession.login("admin@example.com", "test-only-passphrase")).thenReturn(authenticationResult);

        ResponseEntity<?> response = controller.login(new LoginRequest("admin@example.com", "test-only-passphrase"));

        assertEquals(200, response.getStatusCode().value());
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertEquals(2, cookies.size());
        String accessCookie = cookies.stream().filter(value -> value.startsWith("PEERHOUR_ACCESS=")).findFirst().orElseThrow();
        String refreshCookie = cookies.stream().filter(value -> value.startsWith("PEERHOUR_REFRESH=")).findFirst().orElseThrow();
        assertTrue(accessCookie.contains("HttpOnly"));
        assertTrue(accessCookie.contains("Path=/"));
        assertTrue(accessCookie.contains("SameSite=Lax"));
        assertTrue(accessCookie.contains("Max-Age=300"));
        assertTrue(refreshCookie.contains("HttpOnly"));
        assertTrue(refreshCookie.contains("Path=/api/auth/v1"));
        assertTrue(refreshCookie.contains("SameSite=Lax"));
        var responseBody = (com.peerhour.auth.web.dto.response.AuthenticationResponse) response.getBody();
        assertEquals("ADMIN", responseBody.member().roles().getFirst());
        String serializedBody = new ObjectMapper().findAndRegisterModules().valueToTree(responseBody).toString();
        assertFalse(serializedBody.contains("accessToken"));
        assertFalse(serializedBody.contains("access-token-test-value"));
    }

    @Test
    void passwordLoginForUserUsesTheSameBrowserCookiePolicyWithoutChangingRoles() {
        MemberAccount user = new MemberAccount(
                "user-1", "user@example.com", "PeerHour User", "bcrypt-hash", Set.of(Role.USER),
                AccountStatus.ACTIVE, NOW, NOW);
        AuthenticationResult userSession = new AuthenticationResult(
                user, "user-access-token", NOW.plusSeconds(300), "user-refresh-token");
        when(openSession.login("user@example.com", "user-passphrase")).thenReturn(userSession);

        ResponseEntity<?> response = controller.login(new LoginRequest("user@example.com", "user-passphrase"));

        assertEquals(200, response.getStatusCode().value());
        assertEquals(List.of("USER"), ((com.peerhour.auth.web.dto.response.AuthenticationResponse)
                response.getBody()).member().roles());
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertEquals(2, cookies.size());
        assertTrue(cookies.stream().allMatch(cookie -> cookie.contains("HttpOnly") && cookie.contains("SameSite=Lax")));
        verify(openSession).login("user@example.com", "user-passphrase");
    }

    @Test
    void registrationReturnsOnlyPendingAccountDetailsAndDelegatesToTheUseCase() {
        MemberAccount pendingUser = MemberAccount.pendingUser(
                "user-1", "new-user@example.com", "New User", "bcrypt-hash", NOW);
        when(registerMember.register("new-user@example.com", "New User", "a-long-passphrase"))
                .thenReturn(pendingUser);

        ResponseEntity<RegistrationResponse> response = controller.register(new RegisterMemberRequest(
                "new-user@example.com", "New User", "a-long-passphrase", true));

        assertEquals(201, response.getStatusCode().value());
        assertEquals("new-user@example.com", response.getBody().email());
        assertEquals("PENDING_EMAIL_VERIFICATION", response.getBody().status());
        assertTrue(response.getHeaders().getCacheControl().contains("no-store"));
        String serializedBody = new ObjectMapper().findAndRegisterModules().valueToTree(response.getBody()).toString();
        assertFalse(serializedBody.contains("a-long-passphrase"));
        verify(registerMember).register("new-user@example.com", "New User", "a-long-passphrase");
    }

    @Test
    void refreshRotatesBothBrowserCookies() {
        when(refreshSession.refresh("old-refresh-token")).thenReturn(authenticationResult);

        ResponseEntity<?> response = controller.refresh("old-refresh-token");

        assertEquals(200, response.getStatusCode().value());
        assertEquals(2, response.getHeaders().get(HttpHeaders.SET_COOKIE).size());
        assertTrue(response.getHeaders().get(HttpHeaders.SET_COOKIE).stream()
                .allMatch(cookie -> cookie.contains("SameSite=Lax") && cookie.contains("HttpOnly")));
        verify(refreshSession).refresh("old-refresh-token");
    }

    @Test
    void logoutRevokesRefreshTokenAndClearsBothCookies() {
        ResponseEntity<Void> response = controller.logout("refresh-token-to-revoke");

        assertEquals(204, response.getStatusCode().value());
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertEquals(2, cookies.size());
        assertTrue(cookies.stream().allMatch(value -> value.contains("Max-Age=0")));
        assertTrue(cookies.stream().allMatch(value -> value.contains("SameSite=Lax")));
        verify(logoutMember).logout("refresh-token-to-revoke");
    }
}
