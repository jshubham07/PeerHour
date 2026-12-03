package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.out.RefreshSessionPort;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class LogoutMemberService {

    private final RefreshSessionPort refreshSessions;
    private final Clock clock;

    public LogoutMemberService(RefreshSessionPort refreshSessions, Clock clock) {
        this.refreshSessions = refreshSessions;
        this.clock = clock;
    }

    public void logout(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            refreshSessions.revoke(rawToken, clock.instant());
        }
    }
}
