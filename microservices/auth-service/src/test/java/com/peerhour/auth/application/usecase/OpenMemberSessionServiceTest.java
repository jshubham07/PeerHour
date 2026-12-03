package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.AuthenticateMemberUseCase;
import com.peerhour.auth.application.port.out.AccessTokenIssuerPort;
import com.peerhour.auth.application.port.out.RefreshSessionPort;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OpenMemberSessionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Test
    void authenticatedGoogleMemberGetsPeerHourAccessTokenAndRefreshSession() {
        MemberAccount member = MemberAccount.activeGoogleUser(
                "member-1", "member@example.com", "Member", "random-password-hash", "google-subject", NOW);
        AuthenticateMemberUseCase passwordAuthentication = mock(AuthenticateMemberUseCase.class);
        AccessTokenIssuerPort accessTokens = mock(AccessTokenIssuerPort.class);
        RefreshSessionPort refreshSessions = mock(RefreshSessionPort.class);
        Instant accessExpiry = NOW.plus(Duration.ofMinutes(5));
        when(accessTokens.issue(member)).thenReturn(new AccessTokenIssuerPort.IssuedAccessToken("peerhour-jwt", accessExpiry));
        when(refreshSessions.create("member-1", NOW.plus(Duration.ofHours(24)))).thenReturn("refresh-token");
        OpenMemberSessionService service = new OpenMemberSessionService(
                passwordAuthentication, accessTokens, refreshSessions,
                Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofHours(24));

        var result = service.openForAuthenticatedAccount(member);

        assertEquals(member, result.account());
        assertEquals("peerhour-jwt", result.accessToken());
        assertEquals(accessExpiry, result.accessTokenExpiresAt());
        assertEquals("refresh-token", result.refreshToken());
        verify(accessTokens).issue(member);
        verify(refreshSessions).create("member-1", NOW.plus(Duration.ofHours(24)));
    }
}
