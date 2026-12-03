package com.peerhour.gateway.config;

import com.peerhour.gateway.security.GatewayJwtRolesConverter;
import com.peerhour.gateway.security.PeerHourBearerTokenResolver;
import com.peerhour.gateway.security.GatewayCsrfAccessDeniedHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class GatewaySecurityConfiguration {

    @Bean
    BearerTokenResolver peerHourBearerTokenResolver() {
        return new PeerHourBearerTokenResolver();
    }

    @Bean
    SecurityFilterChain gatewaySecurityFilterChain(
            HttpSecurity http,
            GatewayJwtRolesConverter rolesConverter,
            BearerTokenResolver bearerTokenResolver,
            GatewayCsrfAccessDeniedHandler csrfAccessDeniedHandler,
            @Value("${peerhour.security.cookie.secure:true}") boolean secureCookies) throws Exception {
        CookieCsrfTokenRepository csrfTokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokens.setCookieCustomizer(cookie -> cookie.path("/").sameSite("Strict").secure(secureCookies));

        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokens)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .withObjectPostProcessor(new ObjectPostProcessor<CsrfFilter>() {
                            @Override
                            public <O extends CsrfFilter> O postProcess(O filter) {
                                filter.setAccessDeniedHandler(csrfAccessDeniedHandler);
                                return filter;
                            }
                        }))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                "/",
                                "/how-it-works",
                                "/skills",
                                "/skills/**",
                                "/members/**",
                                "/about",
                                "/contact",
                                "/login",
                                "/register",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/icons/**",
                                "/favicon.ico",
                                "/api/csrf",
                                "/api/auth/v1/register",
                                "/api/auth/v1/login",
                                "/api/auth/v1/refresh",
                                "/api/auth/v1/logout",
                                "/api/auth/v1/verify-email",
                                "/api/auth/v1/verification/resend",
                                "/api/auth/v1/admin/bootstrap",
                                "/oauth2/authorization/**",
                                "/login/oauth2/code/**",
                                "/actuator/health/**",
                                "/actuator/info")
                        .permitAll()
                        .requestMatchers("/admin/**", "/api/auth/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/user/**").hasRole("USER")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(bearerTokenResolver)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter)))
                .build();
    }

}
