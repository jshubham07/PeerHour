package com.peerhour.assistant.config;

import org.junit.jupiter.api.Test;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration;
import org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiTextEmbeddingAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class OptionalGeminiAutoConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    GoogleGenAiChatAutoConfiguration.class,
                    GoogleGenAiTextEmbeddingAutoConfiguration.class))
            .withPropertyValues(
                    "spring.ai.model.chat=none",
                    "spring.ai.model.embedding.text=none");

    @Test
    void applicationContextStartsWithoutOptionalGeminiCredentials() {
        contextRunner.run(context -> assertThat(context).hasNotFailed());
    }
}
