package com.peerhour.gateway.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;

public class PeerHourBearerTokenResolver implements BearerTokenResolver {

    public static final String ACCESS_COOKIE = "PEERHOUR_ACCESS";

    private final BearerTokenResolver authorizationHeaderResolver = new DefaultBearerTokenResolver();

    @Override
    public String resolve(HttpServletRequest request) {
        if (isGoogleOAuthBrowserTransfer(request)) {
            return null;
        }
        String authorizationHeaderToken = authorizationHeaderResolver.resolve(request);
        if (authorizationHeaderToken != null) {
            return authorizationHeaderToken;
        }

        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (ACCESS_COOKIE.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private boolean isGoogleOAuthBrowserTransfer(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/oauth2/authorization/") || path.startsWith("/login/oauth2/code/");
    }
}
