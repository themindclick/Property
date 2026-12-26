package com.propsell.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.propsell.adapter.ai.AnthropicAgent;
import com.propsell.config.AiProperties;
import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.PropertyType;
import com.propsell.domain.model.Sender;
import com.propsell.domain.port.AiAgent;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AnthropicAgentTest {

    private final AiProperties props = new AiProperties("anthropic", "Test Realty",
            new AiProperties.Anthropic("key123", "claude-sonnet-5-5", "https://api.anthropic.com", 400));

    private AiAgent.AgentRequest request() {
        Conversation c = Conversation.start(Channel.WHATSAPP, "94770000000", "Buyer", "+94770000000", Instant.now());
        c.addMessage(Sender.BUYER, "Is the Kottawa land available?", Instant.now(), DeliveryStatus.READ, null);
        Property p = new Property("PS-1", PropertyType.LAND, "Horizon Plot", "Kottawa", 12.8, null, null, null, 12.5, null, "", null, Instant.now());
        return new AiAgent.AgentRequest(c, List.of(p));
    }

    @Test
    void sendsConversationAndReturnsClaudeText() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(header("x-api-key", "key123"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(jsonPath("$.model").value("claude-sonnet-5-5"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.system").value(org.hamcrest.Matchers.containsString("Horizon Plot")))
                .andRespond(withSuccess("{\"content\":[{\"type\":\"text\",\"text\":\"Yes, it is available. [HANDOFF]\"}]}", MediaType.APPLICATION_JSON));

        AiAgent.AgentReply reply = new AnthropicAgent(builder, props).reply(request());

        assertThat(reply.text()).isEqualTo("Yes, it is available.");
        assertThat(reply.handoff()).isTrue();
        server.verify();
    }

    @Test
    void fallsBackToRulesWhenTheApiFails() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.anthropic.com/v1/messages")).andRespond(withServerError());

        AiAgent.AgentReply reply = new AnthropicAgent(builder, props).reply(request());

        assertThat(reply.text()).contains("Kottawa");
    }
}
