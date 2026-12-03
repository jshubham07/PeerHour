package com.peerhour.auth.application.port.out;

import java.time.Instant;
import java.util.Optional;

public interface VerificationChallengePort {

    Optional<Instant> mostRecentCreatedAt(String accountId, String purpose);

    void replaceActive(String accountId, String purpose, String codeHash, Instant now, Instant expiresAt);

    boolean consume(String accountId, String purpose, String codeHash, Instant now, int maximumAttempts);

    void recordFailedAttempt(String accountId, String purpose, Instant now, int maximumAttempts);

    void invalidateActive(String accountId, String purpose, Instant now);
}
