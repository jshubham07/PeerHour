package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.dto.AuthenticationResult;
import com.peerhour.auth.application.port.in.AuthenticateMemberUseCase;
import com.peerhour.auth.application.port.out.AccessTokenIssuerPort;
import com.peerhour.auth.application.port.out.RefreshSessionPort;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class OpenMemberSessionService {

    private final AuthenticateMemberUseCase authenticate;
    private final AccessTokenIssuerPort accessTokens;
    private final RefreshSessionPort refreshSessions;
    private final Clock clock;
    private final Duration refreshLifetime;

    public OpenMemberSessionService(
            AuthenticateMemberUseCase authenticate,
            AccessTokenIssuerPort accessTokens,
            RefreshSessionPort refreshSessions,
            Clock clock,
            @Value("${peerhour.security.jwt.refresh-lifetime:PT720H}") Duration refreshLifetime) {
        this.authenticate = authenticate;
        this.accessTokens = accessTokens;
        this.refreshSessions = refreshSessions;
        this.clock = clock;
        this.refreshLifetime = refreshLifetime;
    }

    public AuthenticationResult login(String email, String rawPassword) {
        MemberAccount account = authenticate.authenticate(email, rawPassword);
        return openForAuthenticatedAccount(account);
    }

    public AuthenticationResult openForAuthenticatedAccount(MemberAccount account) {
        AccessTokenIssuerPort.IssuedAccessToken issued = accessTokens.issue(account);
        String refresh = refreshSessions.create(account.id(), clock.instant().plus(refreshLifetime));
        return new AuthenticationResult(account, issued.value(), issued.expiresAt(), refresh);
    }
}
