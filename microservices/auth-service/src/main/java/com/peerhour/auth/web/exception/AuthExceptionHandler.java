package com.peerhour.auth.web.exception;

import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.exception.AccountNotAvailableException;
import com.peerhour.auth.domain.exception.AdminBootstrapClosedException;
import com.peerhour.auth.domain.exception.AdminBootstrapUnavailableException;
import com.peerhour.auth.domain.exception.EmailAlreadyRegisteredException;
import com.peerhour.auth.domain.exception.EmailDeliveryFailedException;
import com.peerhour.auth.domain.exception.EmailDeliveryUnavailableException;
import com.peerhour.auth.domain.exception.InvalidCredentialsException;
import com.peerhour.auth.domain.exception.InvalidAdminBootstrapTokenException;
import com.peerhour.auth.domain.exception.InvalidRefreshTokenException;
import com.peerhour.auth.domain.exception.InvalidVerificationCodeException;
import com.peerhour.auth.domain.exception.VerificationResendTooSoonException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice
public class AuthExceptionHandler {

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    ProblemDetail emailAlreadyRegistered() {
        return problem(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "An account with this email address already exists.");
    }

    @ExceptionHandler(AdminBootstrapClosedException.class)
    ProblemDetail adminBootstrapClosed() {
        return problem(HttpStatus.CONFLICT, "ADMIN_BOOTSTRAP_CLOSED", "An administrator already exists or the bootstrap has already been used.");
    }

    @ExceptionHandler(InvalidAdminBootstrapTokenException.class)
    ProblemDetail invalidAdminBootstrapToken() {
        return problem(HttpStatus.UNAUTHORIZED, "INVALID_BOOTSTRAP_TOKEN", "The bootstrap token is invalid.");
    }

    @ExceptionHandler(AdminBootstrapUnavailableException.class)
    ProblemDetail adminBootstrapUnavailable() {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "ADMIN_BOOTSTRAP_UNAVAILABLE", "First-administrator bootstrap is not configured.");
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials() {
        return problem(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "The email address or password is incorrect.");
    }

    @ExceptionHandler(AccountNotAvailableException.class)
    ProblemDetail accountNotAvailable(AccountNotAvailableException exception) {
        String code = exception.status() == AccountStatus.SUSPENDED ? "ACCOUNT_SUSPENDED" : "EMAIL_VERIFICATION_REQUIRED";
        String message = exception.status() == AccountStatus.SUSPENDED
                ? "This account is suspended. Contact PeerHour support."
                : "Verify your email address before signing in.";
        return problem(HttpStatus.FORBIDDEN, code, message);
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    ProblemDetail invalidRefreshToken() {
        return problem(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "The refresh token is invalid or expired. Please sign in again.");
    }

    @ExceptionHandler(InvalidVerificationCodeException.class)
    ProblemDetail invalidVerificationCode() {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_CODE", "The verification code is invalid or expired.");
    }

    @ExceptionHandler(VerificationResendTooSoonException.class)
    ProblemDetail verificationResendTooSoon() {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "VERIFICATION_RESEND_LIMIT", "Wait before requesting another verification code.");
    }

    @ExceptionHandler({EmailDeliveryUnavailableException.class, EmailDeliveryFailedException.class})
    ProblemDetail emailDeliveryUnavailable(RuntimeException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE,
                exception instanceof EmailDeliveryUnavailableException ? "EMAIL_NOT_CONFIGURED" : "EMAIL_DELIVERY_FAILED",
                exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidRequest(MethodArgumentNotValidException exception) {
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "One or more request fields are invalid.");
        detail.setProperty("fieldErrors", exception.getBindingResult().getFieldErrors().stream()
                .collect(java.util.stream.Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage(),
                        (first, ignored) -> first)));
        return detail;
    }

    private ProblemDetail problem(HttpStatus status, String code, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(code.replace('_', ' '));
        detail.setType(URI.create("urn:peerhour:auth:" + code.toLowerCase(java.util.Locale.ROOT).replace('_', '-')));
        detail.setProperty("code", code);
        return detail;
    }
}
