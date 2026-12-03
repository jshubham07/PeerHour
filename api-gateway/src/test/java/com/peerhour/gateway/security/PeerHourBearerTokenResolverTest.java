package com.peerhour.gateway.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PeerHourBearerTokenResolverTest {

    private final PeerHourBearerTokenResolver resolver = new PeerHourBearerTokenResolver();

    @Test
    void readsBrowserAccessCookieWhenNoAuthorizationHeaderIsPresent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(PeerHourBearerTokenResolver.ACCESS_COOKIE, "cookie-jwt"));

        assertEquals("cookie-jwt", resolver.resolve(request));
    }

    @Test
    void authorizationHeaderTakesPrecedenceForApiClients() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer header-jwt");
        request.setCookies(new Cookie(PeerHourBearerTokenResolver.ACCESS_COOKIE, "cookie-jwt"));

        assertEquals("header-jwt", resolver.resolve(request));
    }

    @Test
    void returnsNoTokenWhenNoSupportedCredentialIsPresent() {
        assertNull(resolver.resolve(new MockHttpServletRequest()));
    }

    @Test
    void ignoresPeerHourCredentialsOnGoogleAuthorizationAndCallbackRequests() {
        MockHttpServletRequest start = new MockHttpServletRequest();
        start.setServletPath("/oauth2/authorization/google");
        start.setParameter("link", "true");
        start.addHeader("Authorization", "Bearer peerhour-jwt");
        start.setCookies(new Cookie(PeerHourBearerTokenResolver.ACCESS_COOKIE, "expired-or-valid-jwt"));
        MockHttpServletRequest callback = new MockHttpServletRequest();
        callback.setServletPath("/login/oauth2/code/google");
        callback.setCookies(new Cookie(PeerHourBearerTokenResolver.ACCESS_COOKIE, "expired-or-valid-jwt"));

        assertNull(resolver.resolve(start));
        assertNull(resolver.resolve(callback));
    }

}
