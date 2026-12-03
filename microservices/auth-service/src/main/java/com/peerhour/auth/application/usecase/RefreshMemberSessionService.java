package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.dto.AuthenticationResult;
import com.peerhour.auth.application.port.out.AccessTokenIssuerPort;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.RefreshSessionPort;
import com.peerhour.auth.domain.exception.InvalidRefreshTokenException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

@Service
public class RefreshMemberSessionService {

    private final MemberAccountRepositoryPort accounts;
    private final AccessTokenIssuerPort accessTokens;
    private final RefreshSessionPort refreshSessions;
    private final Clock clock;
    private final Duration refreshLifetime;

    public RefreshMemberSessionService(
            MemberAccountRepositoryPort accounts,
            AccessTokenIssuerPort accessTokens,
            RefreshSessionPort refreshSessions,
            Clock clock,
            @Value("${peerhour.security.jwt.refresh-lifetime:PT720H}") Duration refreshLifetime) {
        this.accounts = accounts;
        this.accessTokens = accessTokens;
        this.refreshSessions = refreshSessions;
        this.clock = clock;
        this.refreshLifetime = refreshLifetime;
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public AuthenticationResult refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        var now = clock.instant();
        var rotated = refreshSessions.rotate(rawToken, now, now.plus(refreshLifetime))
                .orElseThrow(InvalidRefreshTokenException::new);
        MemberAccount account = accounts.findById(rotated.accountId())
                .orElseThrow(InvalidRefreshTokenException::new);
        if (account.status() != com.peerhour.auth.domain.enums.AccountStatus.ACTIVE) {
            refreshSessions.revoke(rotated.replacementRawToken(), now);
            throw new InvalidRefreshTokenException();
        }
        AccessTokenIssuerPort.IssuedAccessToken accessToken = accessTokens.issue(account);
        return new AuthenticationResult(
                account,
                accessToken.value(),
                accessToken.expiresAt(),
                rotated.replacementRawToken());
    }
}
