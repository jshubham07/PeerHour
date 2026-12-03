package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.application.port.in.AuthenticateGoogleMemberUseCase;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GoogleOidcUserServiceTest {
    @SuppressWarnings("unchecked")
    private final OAuth2UserService<OidcUserRequest, OidcUser> providerUserService = mock(OAuth2UserService.class);
    private final AuthenticateGoogleMemberUseCase authenticateGoogle = mock(AuthenticateGoogleMemberUseCase.class);
    private final GoogleOidcUserService service = new GoogleOidcUserService(providerUserService, authenticateGoogle);

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void rejectsAnUnverifiedGoogleEmailBeforeCallingAccountUseCases() {
        when(providerUserService.loadUser(any())).thenReturn(googleUser(false));

        assertThrows(OAuth2AuthenticationException.class, () -> service.loadUser(mock(OidcUserRequest.class)));
        verifyNoInteractions(authenticateGoogle);
    }

    @Test
    void sendsVerifiedGoogleIdentityToAccountResolution() {
        MemberAccount account = account("account-1", "member@example.com");
        when(providerUserService.loadUser(any())).thenReturn(googleUser(true));
        when(authenticateGoogle.authenticate(any())).thenReturn(account);

        OidcUser authenticated = service.loadUser(mock(OidcUserRequest.class));

        assertInstanceOf(GoogleOidcUser.class, authenticated);
        assertSame(account, ((GoogleOidcUser) authenticated).account());
        verify(authenticateGoogle).authenticate(argThat(identity -> identity.subject().equals("google-subject")
                && identity.email().equals("member@example.com") && identity.displayName().equals("Peer Member")));
    }

    @Test
    void obsoleteLinkQueryDoesNotChangeNormalGoogleAccountResolution() {
        MemberAccount account = account("account-1", "member@example.com");
        when(providerUserService.loadUser(any())).thenReturn(googleUser(true));
        when(authenticateGoogle.authenticate(any())).thenReturn(account);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorization/google");
        request.setParameter("link", "true");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, mock(HttpServletResponse.class)));

        OidcUser authenticated = service.loadUser(mock(OidcUserRequest.class));

        assertSame(account, ((GoogleOidcUser) authenticated).account());
        verify(authenticateGoogle).authenticate(argThat(identity -> identity.subject().equals("google-subject")));
    }

    private static OidcUser googleUser(boolean verified) {
        Instant now = Instant.parse("2026-01-02T03:04:05Z");
        Map<String, Object> claims = Map.of(
                "iss", "https://accounts.google.com",
                "sub", "google-subject",
                "aud", List.of("client-id"),
                "iat", now,
                "exp", now.plusSeconds(300),
                "email", "member@example.com",
                "email_verified", verified,
                "name", "Peer Member");
        OidcIdToken idToken = new OidcIdToken("validated-test-id-token", now, now.plusSeconds(300), claims);
        OidcUserInfo userInfo = new OidcUserInfo(Map.of(
                "sub", "google-subject",
                "email", "member@example.com",
                "email_verified", verified,
                "name", "Peer Member"));
        return new DefaultOidcUser(Set.of(new SimpleGrantedAuthority("ROLE_USER")), idToken, userInfo, "sub");
    }

    private static MemberAccount account(String id, String email) {
        Instant now = Instant.parse("2026-01-02T03:04:05Z");
        return new MemberAccount(id, email, "Peer Member", "stored-hash", Set.of(Role.USER),
                AccountStatus.ACTIVE, now, now, "google-subject");
    }
}
