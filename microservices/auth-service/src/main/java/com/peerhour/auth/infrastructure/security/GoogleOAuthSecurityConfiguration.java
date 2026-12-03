package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.config.GoogleOAuthAvailableCondition;
import com.peerhour.auth.infrastructure.persistence.repository.MongoOAuth2AuthorizationRequestRepository;
import com.peerhour.auth.web.oauth.GoogleOAuthFailureHandler;
import com.peerhour.auth.web.oauth.GoogleOAuthSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.oidc.authentication.OidcAuthorizationCodeAuthenticationProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Conditional(GoogleOAuthAvailableCondition.class)
public class GoogleOAuthSecurityConfiguration {

    @Bean
    org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository googleAuthorizedClientRepository() {
        return new org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository() {
            @Override
            public <T extends org.springframework.security.oauth2.client.OAuth2AuthorizedClient> T loadAuthorizedClient(
                    String clientRegistrationId,
                    org.springframework.security.core.Authentication principal,
                    jakarta.servlet.http.HttpServletRequest request) {
                return null;
            }

            @Override
            public void saveAuthorizedClient(
                    org.springframework.security.oauth2.client.OAuth2AuthorizedClient authorizedClient,
                    org.springframework.security.core.Authentication principal,
                    jakarta.servlet.http.HttpServletRequest request,
                    jakarta.servlet.http.HttpServletResponse response) {
            }

            @Override
            public void removeAuthorizedClient(
                    String clientRegistrationId,
                    org.springframework.security.core.Authentication principal,
                    jakarta.servlet.http.HttpServletRequest request,
                    jakarta.servlet.http.HttpServletResponse response) {
            }
        };
    }

    @Bean
    @Order(1)
    SecurityFilterChain googleOAuthFilterChain(
            HttpSecurity http,
            MongoOAuth2AuthorizationRequestRepository authorizationRequests,
            GoogleOidcUserService oidcUserService,
            GoogleOAuthSuccessHandler successHandler,
            GoogleOAuthFailureHandler failureHandler,
            JwtDecoderFactory<ClientRegistration> idTokenDecoderFactory,
            org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository authorizedClients)
            throws Exception {
        return http
                .securityMatcher("/oauth2/authorization/**", "/login/oauth2/code/**")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/oauth2/authorization/**", "/login/oauth2/code/**").permitAll()
                        .anyRequest().denyAll())
                .oauth2Login(login -> login
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestRepository(authorizationRequests))
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                        .authorizedClientRepository(authorizedClients)
                        .successHandler(successHandler)
                        .failureHandler(failureHandler)
                        .withObjectPostProcessor(new ObjectPostProcessor<OidcAuthorizationCodeAuthenticationProvider>() {
                            @Override
                            public OidcAuthorizationCodeAuthenticationProvider postProcess(
                                    OidcAuthorizationCodeAuthenticationProvider provider) {
                                provider.setJwtDecoderFactory(idTokenDecoderFactory);
                                return provider;
                            }
                        }))
                .build();
    }
}
