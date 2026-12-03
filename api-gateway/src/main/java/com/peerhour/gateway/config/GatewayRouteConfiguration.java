package com.peerhour.gateway.config;

import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.web.servlet.function.RequestPredicates.path;

@Configuration
public class GatewayRouteConfiguration {

    @Bean
    RouterFunction<ServerResponse> authApiRoute() {
        return GatewayRouterFunctions.route("auth-api")
                .route(path("/api/auth/**"), HandlerFunctions.http())
                .filter(lb("auth-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> googleOAuthRoute() {
        return GatewayRouterFunctions.route("google-oauth")
                .route(path("/oauth2/authorization/**").or(path("/login/oauth2/code/**")), HandlerFunctions.http())
                .filter(lb("auth-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> marketplaceApiRoute() {
        return GatewayRouterFunctions.route("marketplace-api")
                .route(path("/api/marketplace/**"), HandlerFunctions.http())
                .filter(lb("marketplace-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> exchangeApiRoute() {
        return GatewayRouterFunctions.route("exchange-api")
                .route(path("/api/exchange/**"), HandlerFunctions.http())
                .filter(lb("exchange-service"))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> assistantApiRoute() {
        return GatewayRouterFunctions.route("assistant-api")
                .route(path("/api/assistant/**"), HandlerFunctions.http())
                .filter(lb("ai-assistant-service"))
                .build();
    }
}
