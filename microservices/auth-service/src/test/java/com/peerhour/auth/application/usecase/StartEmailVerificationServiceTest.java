package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.out.VerificationChallengePort;
import com.peerhour.auth.application.port.out.VerificationCodePort;
import com.peerhour.auth.application.port.out.VerificationEmailPort;
import com.peerhour.auth.domain.exception.EmailDeliveryFailedException;
import com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException;
import com.peerhour.auth.domain.exception.VerificationResendTooSoonException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StartEmailVerificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Mock
    private VerificationChallengePort challenges;
    @Mock
    private VerificationCodePort codes;
    @Mock
    private VerificationEmailPort email;

    private StartEmailVerificationService service;

    @BeforeEach
    void setUp() {
        service = new StartEmailVerificationService(
                challenges,
                codes,
                email,
                Clock.fixed(NOW, ZoneOffset.UTC),
                Duration.ofMinutes(10),
                Duration.ofMinutes(1));
    }

    @Test
    void storesOnlyTheHashedCodeAndSendsItWithConfiguredLifetime() {
        when(email.isConfigured()).thenReturn(true);
        when(challenges.mostRecentCreatedAt("account-1", StartEmailVerificationService.PURPOSE))
                .thenReturn(Optional.empty());
        when(codes.generate()).thenReturn("123456");
        when(codes.hash("account-1", "123456")).thenReturn("hmac-hash");

        service.start("account-1", "person@example.com", "Sam Person");

        verify(challenges).replaceActive(
                "account-1", StartEmailVerificationService.PURPOSE, "hmac-hash", NOW, NOW.plus(Duration.ofMinutes(10)));
        verify(email).sendVerificationCode("person@example.com", "Sam Person", "123456", Duration.ofMinutes(10));
    }

    @Test
    void rejectsWhenEmailDeliveryIsNotConfiguredWithoutCreatingAChallenge() {
        when(email.isConfigured()).thenReturn(false);

        assertThrows(EmailDeliveryUnavailableException.class,
                () -> service.start("account-1", "person@example.com", "Sam Person"));

        verify(challenges, never()).replaceActive(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(codes, never()).generate();
    }

    @Test
    void enforcesTheResendCooldown() {
        when(email.isConfigured()).thenReturn(true);
        when(challenges.mostRecentCreatedAt("account-1", StartEmailVerificationService.PURPOSE))
                .thenReturn(Optional.of(NOW.minusSeconds(30)));

        assertThrows(VerificationResendTooSoonException.class,
                () -> service.start("account-1", "person@example.com", "Sam Person"));

        verify(codes, never()).generate();
        verify(email, never()).sendVerificationCode(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void invalidatesTheChallengeWhenEmailDeliveryFails() {
        when(email.isConfigured()).thenReturn(true);
        when(challenges.mostRecentCreatedAt("account-1", StartEmailVerificationService.PURPOSE))
                .thenReturn(Optional.empty());
        when(codes.generate()).thenReturn("123456");
        when(codes.hash("account-1", "123456")).thenReturn("hmac-hash");
        doThrow(new IllegalStateException("smtp unavailable"))
                .when(email).sendVerificationCode("person@example.com", "Sam Person", "123456", Duration.ofMinutes(10));

        assertThrows(EmailDeliveryFailedException.class,
                () -> service.start("account-1", "person@example.com", "Sam Person"));

        verify(challenges).invalidateActive("account-1", StartEmailVerificationService.PURPOSE, NOW);
    }
}
