package com.propsell.adapter.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.propsell.config.AiProperties;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.Sender;
import com.propsell.domain.port.AiAgent;
import com.propsell.service.VisitService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * ADAPTER: writes replies with Claude through the Anthropic Messages API.
 * Turn it on with propsell.ai.provider=anthropic and ANTHROPIC_API_KEY. If the API fails,
 * it falls back to the rules agent so the buyer still gets an answer.
 */
@Component
@ConditionalOnProperty(name = "propsell.ai.provider", havingValue = "anthropic")
public class AnthropicAgent implements AiAgent {

    static final String HANDOFF_TOKEN = "[HANDOFF]";
    private static final Logger log = LoggerFactory.getLogger(AnthropicAgent.class);
    private static final int HISTORY_LIMIT = 20;

    private final RestClient client;
    private final AiProperties props;
    private final RuleBasedAgent fallback = new RuleBasedAgent();

    public AnthropicAgent(RestClient.Builder builder, AiProperties props) {
        this.props = props;
        this.client = builder
                .baseUrl(props.anthropic().baseUrl())
                .defaultHeader("x-api-key", props.anthropic().apiKey())
                .defaultHeader("anthropic-version", "2023-06-01")
                .build();
    }

    @Override
    public AgentReply reply(AgentRequest request) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.anthropic().model());
            body.put("max_tokens", props.anthropic().maxTokens());
            body.put("system", systemPrompt(request.inventory()));
            body.put("messages", turns(request.conversation().getMessages()));

            JsonNode json = client.post()
                    .uri("/v1/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            StringBuilder text = new StringBuilder();
            if (json != null) {
                for (JsonNode part : json.path("content")) {
                    if ("text".equals(part.path("type").asText())) {
                        text.append(part.path("text").asText());
                    }
                }
            }
            String raw = text.toString();
            boolean handoff = raw.contains(HANDOFF_TOKEN);
            String clean = raw.replace(HANDOFF_TOKEN, "").trim();
            if (clean.isEmpty()) {
                return fallback.reply(request);
            }
            return new AgentReply(clean, handoff);
        } catch (RuntimeException e) {
            log.error("Anthropic call failed, using rules agent instead: {}", e.getMessage());
            return fallback.reply(request);
        }
    }

    String systemPrompt(List<Property> inventory) {
        String slots = VisitService.TIME_SLOTS.stream().map(Object::toString).collect(Collectors.joining(", "));
        String listings = inventory.isEmpty()
                ? "(no listings yet)"
                : inventory.stream().map(AnthropicAgent::line).collect(Collectors.joining("\n"));
        return "You are the WhatsApp sales assistant for " + props.companyName() + ", a property agency in Sri Lanka.\n"
                + "Write like a friendly, professional human: 1 to 3 short sentences, no markdown.\n"
                + "Reply in the buyer's language (English, Sinhala or Tamil).\n"
                + "Only talk about the listings below. Never invent listings, prices, deeds or availability.\n"
                + "Prices are in LKR millions. Naturally find out the buyer's budget, preferred area, timeline and financing.\n"
                + "Site visits are possible at these times each day: " + slots + ".\n"
                + "If the buyer asks for a human, needs loan or legal advice, is upset, or you cannot answer from the listings, "
                + "answer politely and end your reply with the exact token " + HANDOFF_TOKEN + ".\n\n"
                + "LISTINGS:\n" + listings;
    }

    private static String line(Property p) {
        return "- " + p.id() + " | " + p.title() + " | " + p.type().value() + " | " + p.location() + " | "
                + p.priceLabel() + " | " + p.sizeLabel() + (p.description().isBlank() ? "" : " | " + p.description());
    }

    /** Anthropic needs alternating user and assistant turns that start with a user turn. */
    static List<Map<String, String>> turns(List<Message> messages) {
        int from = Math.max(0, messages.size() - HISTORY_LIMIT);
        List<Map<String, String>> out = new ArrayList<>();
        for (Message m : messages.subList(from, messages.size())) {
            String role = m.sender() == Sender.BUYER ? "user" : "assistant";
            if (!out.isEmpty() && out.get(out.size() - 1).get("role").equals(role)) {
                Map<String, String> last = out.get(out.size() - 1);
                out.set(out.size() - 1, Map.of("role", role, "content", last.get("content") + "\n" + m.text()));
            } else {
                out.add(Map.of("role", role, "content", m.text()));
            }
        }
        while (!out.isEmpty() && out.get(0).get("role").equals("assistant")) {
            out.remove(0);
        }
        if (out.isEmpty()) {
            out.add(Map.of("role", "user", "content", "Hello"));
        }
        return out;
    }
}
