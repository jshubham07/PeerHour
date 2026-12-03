package com.peerhour.auth.web.cookie;

import com.peerhour.auth.application.dto.AuthenticationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

@Component
public class BrowserSessionCookieFactory {

    public static final String ACCESS_COOKIE = "PEERHOUR_ACCESS";
    public static final String REFRESH_COOKIE = "PEERHOUR_REFRESH";

    private final boolean secureCookies;
    private final Duration refreshLifetime;
    private final Clock clock;

    public BrowserSessionCookieFactory(
            @Value("${peerhour.security.cookie.secure:true}") boolean secureCookies,
            @Value("${peerhour.security.jwt.refresh-lifetime:PT720H}") Duration refreshLifetime,
            Clock clock) {
        this.secureCookies = secureCookies;
        this.refreshLifetime = refreshLifetime;
        this.clock = clock;
    }

    public List<ResponseCookie> issue(AuthenticationResult result) {
        Duration accessLifetime = Duration.between(clock.instant(), result.accessTokenExpiresAt());
        if (accessLifetime.isNegative()) {
            accessLifetime = Duration.ZERO;
        }
        return List.of(
                ResponseCookie.from(ACCESS_COOKIE, result.accessToken())
                        .httpOnly(true)
                        .secure(secureCookies)
                        .sameSite("Lax")
                        .path("/")
                        .maxAge(accessLifetime)
                        .build(),
                ResponseCookie.from(REFRESH_COOKIE, result.refreshToken())
                        .httpOnly(true)
                        .secure(secureCookies)
                        .sameSite("Lax")
                        .path("/api/auth/v1")
                        .maxAge(refreshLifetime)
                        .build());
    }

    public List<ResponseCookie> clear() {
        return List.of(
                ResponseCookie.from(ACCESS_COOKIE, "")
                        .httpOnly(true)
                        .secure(secureCookies)
                        .sameSite("Lax")
                        .path("/")
                        .maxAge(Duration.ZERO)
                        .build(),
                ResponseCookie.from(REFRESH_COOKIE, "")
                        .httpOnly(true)
                        .secure(secureCookies)
                        .sameSite("Lax")
                        .path("/api/auth/v1")
                        .maxAge(Duration.ZERO)
                        .build());
    }
}
