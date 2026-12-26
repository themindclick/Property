package com.propsell.adapter.messaging.whatsapp;

import com.propsell.config.WhatsAppProperties;
import com.propsell.domain.model.Channel;
import com.propsell.domain.port.MessagingGateway;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * ADAPTER: sends text messages through the WhatsApp Business Cloud API (Meta).
 * Note: Meta only allows free text within 24 hours after the buyer's last message.
 * Later messages must be approved template messages (see the guide, "Known limits").
 */
@Component
@ConditionalOnProperty(name = "propsell.whatsapp.enabled", havingValue = "true")
public class WhatsAppCloudGateway implements MessagingGateway {

    private final RestClient client;
    private final WhatsAppProperties props;

    public WhatsAppCloudGateway(RestClient.Builder builder, WhatsAppProperties props) {
        this.props = props;
        this.client = builder
                .baseUrl(props.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.accessToken())
                .build();
    }

    @Override
    public Channel channel() {
        return Channel.WHATSAPP;
    }

    @Override
    public void send(OutboundMessage message) {
        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "recipient_type", "individual",
                "to", message.recipient().replaceAll("[^0-9]", ""),
                "type", "text",
                "text", Map.of("preview_url", false, "body", message.text()));
        client.post()
                .uri("/{version}/{phoneNumberId}/messages", props.apiVersion(), props.phoneNumberId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
