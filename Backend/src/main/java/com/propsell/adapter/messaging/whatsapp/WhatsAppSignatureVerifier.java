package com.propsell.adapter.messaging.whatsapp;

import com.propsell.config.AppProperties;
import com.propsell.config.WhatsAppProperties;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** Checks Meta's X-Hub-Signature-256 header so strangers cannot post fake buyer messages. */
@Component
public class WhatsAppSignatureVerifier {

    private final WhatsAppProperties props;
    private final AppProperties app;

    public WhatsAppSignatureVerifier(WhatsAppProperties props, AppProperties app) {
        this.props = props;
        this.app = app;
    }

    public boolean isValid(String rawBody, String header) {
        if (props.appSecret().isBlank()) {
            return app.dev().enabled(); // no secret configured: only allowed in dev mode
        }
        if (header == null || !header.startsWith("sha256=")) {
            return false;
        }
        return MessageDigest.isEqual(
                header.substring(7).toLowerCase().getBytes(StandardCharsets.UTF_8),
                sign(rawBody, props.appSecret()).getBytes(StandardCharsets.UTF_8));
    }

    public static String sign(String body, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }
}
