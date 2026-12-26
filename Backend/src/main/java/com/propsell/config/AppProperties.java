package com.propsell.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** General settings. Values come from application.yml (and environment variables). */
@ConfigurationProperties(prefix = "propsell")
public record AppProperties(
        @DefaultValue("Asia/Colombo") String timezone,
        @DefaultValue User user,
        @DefaultValue Cors cors,
        @DefaultValue Uploads uploads,
        @DefaultValue Security security,
        @DefaultValue Dev dev) {

    /** Shown in the top bar until real logins exist. */
    public record User(
            @DefaultValue("Sahan N.") String name,
            @DefaultValue("Sahan") String firstName,
            @DefaultValue("SN") String initials,
            @DefaultValue("Senior Sales Agent") String role,
            @DefaultValue("Colombo Branch") String branch) {
    }

    public record Cors(@DefaultValue("http://localhost:5173") List<String> allowedOrigins) {
    }

    public record Uploads(
            @DefaultValue("uploads") String directory,
            @DefaultValue("/files") String publicPath,
            @DefaultValue("") String publicBaseUrl) {
    }

    /** A simple shared key for the CRM API. Empty means "off". Replace with real login later. */
    public record Security(@DefaultValue("") String apiKey) {
    }

    /** Developer helpers: the WhatsApp simulator endpoint and unsigned webhooks. Keep false in production. */
    public record Dev(@DefaultValue("false") boolean enabled) {
    }
}
