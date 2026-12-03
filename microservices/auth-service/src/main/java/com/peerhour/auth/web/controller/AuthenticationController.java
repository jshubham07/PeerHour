package com.peerhour.auth.web.controller;

import com.peerhour.auth.application.dto.AuthenticationResult;
import com.peerhour.auth.application.port.in.RegisterMemberUseCase;
import com.peerhour.auth.application.port.in.BootstrapAdministratorUseCase;
import com.peerhour.auth.application.port.in.ResendEmailVerificationUseCase;
import com.peerhour.auth.application.port.in.VerifyEmailUseCase;
import com.peerhour.auth.application.usecase.LogoutMemberService;
import com.peerhour.auth.application.usecase.OpenMemberSessionService;
import com.peerhour.auth.application.usecase.RefreshMemberSessionService;
import com.peerhour.auth.web.dto.request.LoginRequest;
import com.peerhour.auth.web.dto.request.BootstrapAdministratorRequest;
import com.peerhour.auth.web.dto.request.RegisterMemberRequest;
import com.peerhour.auth.web.dto.request.ResendVerificationRequest;
import com.peerhour.auth.web.dto.request.VerifyEmailRequest;
import com.peerhour.auth.web.dto.response.AuthenticationResponse;
import com.peerhour.auth.web.dto.response.AdministratorBootstrapResponse;
import com.peerhour.auth.web.dto.response.RegistrationResponse;
import com.peerhour.auth.web.cookie.BrowserSessionCookieFactory;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/auth/v1")
public class AuthenticationController {

    private final RegisterMemberUseCase registerMember;
    private final OpenMemberSessionService openSession;
    private final RefreshMemberSessionService refreshSession;
    private final LogoutMemberService logoutMember;
    private final VerifyEmailUseCase verifyEmail;
    private final ResendEmailVerificationUseCase resendEmailVerification;
    private final BootstrapAdministratorUseCase bootstrapAdministrator;
    private final BrowserSessionCookieFactory browserCookies;

    public AuthenticationController(
            RegisterMemberUseCase registerMember,
            OpenMemberSessionService openSession,
            RefreshMemberSessionService refreshSession,
            LogoutMemberService logoutMember,
            VerifyEmailUseCase verifyEmail,
            ResendEmailVerificationUseCase resendEmailVerification,
            BootstrapAdministratorUseCase bootstrapAdministrator,
            BrowserSessionCookieFactory browserCookies) {
        this.registerMember = registerMember;
        this.openSession = openSession;
        this.refreshSession = refreshSession;
        this.logoutMember = logoutMember;
        this.verifyEmail = verifyEmail;
        this.resendEmailVerification = resendEmailVerification;
        this.bootstrapAdministrator = bootstrapAdministrator;
        this.browserCookies = browserCookies;
    }

    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegisterMemberRequest request) {
        var member = registerMember.register(request.email(), request.displayName(), request.password());
        return ResponseEntity.status(201)
                .cacheControl(CacheControl.noStore())
                .body(RegistrationResponse.from(member));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        verifyEmail.verify(request.email(), request.code());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/verification/resend")
    public ResponseEntity<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        resendEmailVerification.resend(request.email());
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/admin/bootstrap")
    public ResponseEntity<AdministratorBootstrapResponse> bootstrapAdministrator(
            @RequestHeader(name = "X-PeerHour-Bootstrap-Token", required = false) String bootstrapToken,
            @Valid @RequestBody BootstrapAdministratorRequest request) {
        var administrator = bootstrapAdministrator.bootstrap(
                bootstrapToken, request.email(), request.displayName(), request.password());
        return ResponseEntity.status(201)
                .cacheControl(CacheControl.noStore())
                .body(AdministratorBootstrapResponse.from(administrator));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthenticationResult result = openSession.login(request.email(), request.password());
        return authenticationResponse(result);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthenticationResponse> refresh(
            @CookieValue(name = BrowserSessionCookieFactory.REFRESH_COOKIE, required = false) String refreshToken) {
        return authenticationResponse(refreshSession.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = BrowserSessionCookieFactory.REFRESH_COOKIE, required = false) String refreshToken) {
        logoutMember.logout(refreshToken);
        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .headers(headers -> browserCookies.clear().forEach(cookie ->
                        headers.add(HttpHeaders.SET_COOKIE, cookie.toString())))
                .build();
    }

    private ResponseEntity<AuthenticationResponse> authenticationResponse(AuthenticationResult result) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .headers(headers -> browserCookies.issue(result).forEach(cookie ->
                        headers.add(HttpHeaders.SET_COOKIE, cookie.toString())))
                .body(AuthenticationResponse.from(result));
    }
}
