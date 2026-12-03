package com.peerhour.auth.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

public class GoogleOAuthAvailableCondition implements Condition {
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Environment environment = context.getEnvironment();
        return Boolean.parseBoolean(environment.getProperty("peerhour.oauth.google.enabled", "false"))
                && hasText(environment.getProperty("peerhour.oauth.google.client-id"))
                && hasText(environment.getProperty("peerhour.oauth.google.client-secret"));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
