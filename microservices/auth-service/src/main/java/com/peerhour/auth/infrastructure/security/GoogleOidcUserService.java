package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.application.dto.GoogleIdentity;
import com.peerhour.auth.application.port.in.AuthenticateGoogleMemberUseCase;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;

public final class GoogleOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OAuth2UserService<OidcUserRequest, OidcUser> delegate;
    private final AuthenticateGoogleMemberUseCase authenticateGoogle;

    public GoogleOidcUserService(AuthenticateGoogleMemberUseCase authenticateGoogle) {
        this(new OidcUserService(), authenticateGoogle);
    }

    public GoogleOidcUserService(OAuth2UserService<OidcUserRequest, OidcUser> delegate,
                                 AuthenticateGoogleMemberUseCase authenticateGoogle) {
        this.delegate = delegate;
        this.authenticateGoogle = authenticateGoogle;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) {
        OidcUser googleUser = delegate.loadUser(userRequest);
        OidcIdToken idToken = googleUser.getIdToken();
        Object verifiedClaim = idToken.getClaims().get("email_verified");
        if (!Boolean.parseBoolean(String.valueOf(verifiedClaim))) {
            throw new OAuth2AuthenticationException(new OAuth2Error("unverified_email"),
                    "Google email is not verified.");
        }
        String subject = idToken.getSubject();
        String email = idToken.getClaimAsString("email");
        String displayName = idToken.getClaimAsString("name");
        if (email == null || email.isBlank() || subject == null || subject.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"),
                    "Google did not return a verified account identity.");
        }
        if (displayName == null || displayName.isBlank()) {
            displayName = email.substring(0, email.indexOf('@'));
        }
        GoogleIdentity identity = new GoogleIdentity(subject, email, displayName);
        try {
            return new GoogleOidcUser(googleUser, authenticateGoogle.authenticate(identity));
        } catch (OAuth2AuthenticationException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            throw new OAuth2AuthenticationException(new OAuth2Error("peerhour_authentication_failed"),
                    "PeerHour could not complete Google sign-in.", failure);
        }
    }
}
