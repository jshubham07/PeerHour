package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.application.port.in.AuthenticateGoogleMemberUseCase;
import com.peerhour.auth.config.GoogleOAuthAvailableCondition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistrations;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;

@Configuration
@Conditional(GoogleOAuthAvailableCondition.class)
public class GoogleOAuthClientConfiguration {

    @Bean
    ClientRegistrationRepository googleClientRegistrationRepository(Environment environment) {
        var registration = ClientRegistrations.fromIssuerLocation("https://accounts.google.com")
                .registrationId("google")
                .clientId(environment.getRequiredProperty("peerhour.oauth.google.client-id"))
                .clientSecret(environment.getRequiredProperty("peerhour.oauth.google.client-secret"))
                .redirectUri(environment.getRequiredProperty("peerhour.oauth.google.redirect-uri"))
                .scope("openid", "email", "profile")
                .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build())
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    JwtDecoderFactory<org.springframework.security.oauth2.client.registration.ClientRegistration> googleIdTokenDecoderFactory() {
        return new GoogleIdTokenDecoderFactory();
    }

    @Bean
    GoogleOidcUserService googleOidcUserService(AuthenticateGoogleMemberUseCase authenticateGoogle) {
        return new GoogleOidcUserService(authenticateGoogle);
    }
}
