package com.peerhour.auth.config;

import com.peerhour.auth.infrastructure.security.JwtRolesAuthenticationConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.core.annotation.Order;

@Configuration
public class ServiceSecurityConfiguration {

    @Bean
    @Order(2)
    SecurityFilterChain serviceSecurityFilterChain(
            HttpSecurity http,
            JwtRolesAuthenticationConverter rolesConverter) throws Exception {
        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers(
                                "/api/auth/v1/register",
                                "/api/auth/v1/login",
                                "/api/auth/v1/refresh",
                                "/api/auth/v1/logout",
                                "/api/auth/v1/verify-email",
                                "/api/auth/v1/verification/resend",
                                "/api/auth/v1/admin/bootstrap")
                        .permitAll()
                        .requestMatchers("/api/auth/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.disable())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter)))
                .build();
    }
}
