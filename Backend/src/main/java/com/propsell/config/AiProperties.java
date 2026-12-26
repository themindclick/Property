package com.propsell.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Which AI agent to use: "rules" (offline) or "anthropic" (Claude). */
@ConfigurationProperties(prefix = "propsell.ai")
public record AiProperties(
        @DefaultValue("rules") String provider,
        @DefaultValue("our property agency") String companyName,
        @DefaultValue Anthropic anthropic) {

    public record Anthropic(
            @DefaultValue("") String apiKey,
            @DefaultValue("claude-sonnet-5-5") String model,
            @DefaultValue("https://api.anthropic.com") String baseUrl,
            @DefaultValue("400") int maxTokens) {
    }
}
