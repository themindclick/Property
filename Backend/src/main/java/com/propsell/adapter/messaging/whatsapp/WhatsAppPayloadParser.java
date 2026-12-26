package com.propsell.adapter.messaging.whatsapp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.propsell.domain.model.Channel;
import com.propsell.service.ChatService.InboundMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Turns Meta's webhook JSON into our simple InboundMessage list. Status updates (delivered, read) are skipped. */
@Component
public class WhatsAppPayloadParser {

    private final ObjectMapper mapper;

    public WhatsAppPayloadParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public List<InboundMessage> parse(String json) {
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Webhook body is not valid JSON");
        }
        List<InboundMessage> out = new ArrayList<>();
        for (JsonNode entry : root.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                JsonNode value = change.path("value");
                Map<String, String> names = new HashMap<>();
                for (JsonNode contact : value.path("contacts")) {
                    names.put(contact.path("wa_id").asText(), contact.path("profile").path("name").asText(null));
                }
                for (JsonNode msg : value.path("messages")) {
                    String from = msg.path("from").asText("");
                    if (from.isEmpty()) {
                        continue;
                    }
                    out.add(new InboundMessage(Channel.WHATSAPP, from, names.get(from),
                            msg.path("id").asText(null), textOf(msg)));
                }
            }
        }
        return out;
    }

    private static String textOf(JsonNode msg) {
        String type = msg.path("type").asText("");
        return switch (type) {
            case "text" -> msg.path("text").path("body").asText("");
            case "button" -> msg.path("button").path("text").asText("");
            case "interactive" -> {
                JsonNode i = msg.path("interactive");
                String t = i.path("button_reply").path("title").asText("");
                yield t.isEmpty() ? i.path("list_reply").path("title").asText("") : t;
            }
            default -> "[" + (type.isEmpty() ? "unknown" : type) + " message received]";
        };
    }
}
