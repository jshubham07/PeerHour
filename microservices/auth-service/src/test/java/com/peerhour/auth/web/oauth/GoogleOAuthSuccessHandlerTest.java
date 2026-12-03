package com.peerhour.auth.web.oauth;

import com.peerhour.auth.application.dto.AuthenticationResult;
import com.peerhour.auth.application.usecase.OpenMemberSessionService;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import com.peerhour.auth.infrastructure.security.GoogleOidcUser;
import com.peerhour.auth.web.cookie.BrowserSessionCookieFactory;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleOAuthSuccessHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Test
    void successfulGoogleAuthenticationCreatesPeerHourCookiesAndRedirectsUserToDashboard() throws Exception {
        MemberAccount member = account("member-1", Set.of(Role.USER));
        AuthenticationResult session = new AuthenticationResult(
                member, "peerhour-signed-access-token", NOW.plusSeconds(300), "opaque-refresh-token");
        OpenMemberSessionService openSession = mock(OpenMemberSessionService.class);
        when(openSession.openForAuthenticatedAccount(member)).thenReturn(session);
        GoogleOAuthSuccessHandler handler = handler(openSession);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication(member));

        assertEquals("/user/dashboard", response.getRedirectedUrl());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        List<String> cookies = response.getHeaders("Set-Cookie");
        assertEquals(2, cookies.size());
        String accessCookie = cookies.stream().filter(value -> value.startsWith("PEERHOUR_ACCESS=")).findFirst().orElseThrow();
        String refreshCookie = cookies.stream().filter(value -> value.startsWith("PEERHOUR_REFRESH=")).findFirst().orElseThrow();
        assertTrue(accessCookie.contains("peerhour-signed-access-token"));
        assertTrue(accessCookie.contains("HttpOnly"));
        assertTrue(accessCookie.contains("Path=/;"));
        assertTrue(accessCookie.contains("SameSite=Lax"));
        assertTrue(accessCookie.contains("Max-Age=300"));
        assertTrue(refreshCookie.contains("opaque-refresh-token"));
        assertTrue(refreshCookie.contains("HttpOnly"));
        assertTrue(refreshCookie.contains("Path=/api/auth/v1"));
        assertTrue(refreshCookie.contains("SameSite=Lax"));
        assertTrue(refreshCookie.contains("Max-Age=86400"));
        verify(openSession).openForAuthenticatedAccount(member);
    }

    @Test
    void successfulGoogleAuthenticationKeepsExistingAdministratorRoleDestination() throws Exception {
        MemberAccount administrator = account("admin-1", Set.of(Role.ADMIN));
        AuthenticationResult session = new AuthenticationResult(
                administrator, "peerhour-admin-access", NOW.plusSeconds(300), "opaque-admin-refresh");
        OpenMemberSessionService openSession = mock(OpenMemberSessionService.class);
        when(openSession.openForAuthenticatedAccount(administrator)).thenReturn(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler(openSession).onAuthenticationSuccess(
                new MockHttpServletRequest(), response, authentication(administrator));

        assertEquals("/admin/dashboard", response.getRedirectedUrl());
        assertTrue(response.getHeaders("Set-Cookie").stream()
                .anyMatch(cookie -> cookie.startsWith("PEERHOUR_ACCESS=")));
        verify(openSession).openForAuthenticatedAccount(administrator);
    }

    private static GoogleOAuthSuccessHandler handler(OpenMemberSessionService openSession) {
        return new GoogleOAuthSuccessHandler(openSession,
                new BrowserSessionCookieFactory(false, Duration.ofHours(24), Clock.fixed(NOW, ZoneOffset.UTC)));
    }

    private static UsernamePasswordAuthenticationToken authentication(MemberAccount account) {
        Instant expiry = NOW.plusSeconds(300);
        Map<String, Object> claims = Map.of(
                "iss", "https://accounts.google.com",
                "sub", account.googleSubject() == null ? "google-subject" : account.googleSubject(),
                "aud", List.of("test-client"),
                "iat", NOW,
                "exp", expiry,
                "email", account.email(),
                "email_verified", true,
                "name", account.displayName());
        OidcIdToken idToken = new OidcIdToken("validated-test-id-token", NOW, expiry, claims);
        OidcUserInfo userInfo = new OidcUserInfo(claims);
        String authority = account.roles().contains(Role.ADMIN) ? "ROLE_ADMIN" : "ROLE_USER";
        var delegate = new DefaultOidcUser(List.of(new SimpleGrantedAuthority(authority)), idToken, userInfo, "sub");
        GoogleOidcUser googleUser = new GoogleOidcUser(delegate, account);
        return new UsernamePasswordAuthenticationToken(googleUser, null, googleUser.getAuthorities());
    }

    private static MemberAccount account(String id, Set<Role> roles) {
        return new MemberAccount(id, id + "@example.com", "PeerHour Test", "stored-hash", roles,
                AccountStatus.ACTIVE, NOW, NOW, "google-" + id);
    }
}
