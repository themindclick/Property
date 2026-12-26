package com.propsell.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Settings for the WhatsApp Business Cloud API (Meta). */
@ConfigurationProperties(prefix = "propsell.whatsapp")
public record WhatsAppProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("") String phoneNumberId,
        @DefaultValue("") String accessToken,
        @DefaultValue("") String verifyToken,
        @DefaultValue("") String appSecret,
        @DefaultValue("v21.0") String apiVersion,
        @DefaultValue("https://graph.facebook.com") String baseUrl) {
}
