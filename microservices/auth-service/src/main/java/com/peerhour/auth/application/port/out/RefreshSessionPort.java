package com.peerhour.auth.application.port.out;

import java.time.Instant;
import java.util.Optional;

public interface RefreshSessionPort {

    String create(String accountId, Instant expiresAt);

    Optional<RotatedRefreshSession> rotate(String rawToken, Instant now, Instant nextExpiry);

    void revoke(String rawToken, Instant now);

    record RotatedRefreshSession(String accountId, String replacementRawToken) {
    }
}
