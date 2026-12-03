package com.peerhour.auth.web.oauth;

import com.peerhour.auth.application.usecase.OpenMemberSessionService;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.infrastructure.security.GoogleOidcUser;
import com.peerhour.auth.web.cookie.BrowserSessionCookieFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class GoogleOAuthSuccessHandler implements AuthenticationSuccessHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GoogleOAuthSuccessHandler.class);

    private final OpenMemberSessionService openSession;
    private final BrowserSessionCookieFactory browserCookies;

    public GoogleOAuthSuccessHandler(OpenMemberSessionService openSession, BrowserSessionCookieFactory browserCookies) {
        this.openSession = openSession;
        this.browserCookies = browserCookies;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (!(authentication.getPrincipal() instanceof GoogleOidcUser googleUser)) {
            LOGGER.warn("Google OIDC success handler received an unexpected principal type");
            response.sendRedirect("/login?googleError=true");
            return;
        }
        var result = openSession.openForAuthenticatedAccount(googleUser.account());
        List<String> cookies = browserCookies.issue(result).stream().map(Object::toString).toList();
        cookies.forEach(cookie -> response.addHeader(HttpHeaders.SET_COOKIE, cookie));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader(HttpHeaders.PRAGMA, "no-cache");
        if (request.getSession(false) != null) request.getSession(false).invalidate();
        String destination = result.account().roles().contains(Role.ADMIN) ? "/admin/dashboard" : "/user/dashboard";
        LOGGER.info("Google OIDC authentication created a PeerHour browser session; redirecting by assigned role");
        response.sendRedirect(destination);
    }
}
