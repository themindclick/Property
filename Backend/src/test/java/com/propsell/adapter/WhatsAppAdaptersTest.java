package com.propsell.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.propsell.adapter.messaging.whatsapp.WhatsAppCloudGateway;
import com.propsell.adapter.messaging.whatsapp.WhatsAppPayloadParser;
import com.propsell.adapter.messaging.whatsapp.WhatsAppSignatureVerifier;
import com.propsell.config.AppProperties;
import com.propsell.config.WhatsAppProperties;
import com.propsell.domain.port.MessagingGateway;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class WhatsAppAdaptersTest {

    private static final String PAYLOAD = """
            {"object":"whatsapp_business_account","entry":[{"id":"1","changes":[{"field":"messages","value":{
              "messaging_product":"whatsapp",
              "contacts":[{"profile":{"name":"Kasun Perera"},"wa_id":"94772348812"}],
              "messages":[{"from":"94772348812","id":"wamid.ABC","timestamp":"1","type":"text","text":{"body":"Hi there"}}]
            }}]}]}
            """;

    @Test
    void parserReadsMetaPayload() {
        var messages = new WhatsAppPayloadParser(new ObjectMapper()).parse(PAYLOAD);
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).externalId()).isEqualTo("94772348812");
        assertThat(messages.get(0).senderName()).isEqualTo("Kasun Perera");
        assertThat(messages.get(0).externalMessageId()).isEqualTo("wamid.ABC");
        assertThat(messages.get(0).text()).isEqualTo("Hi there");
    }

    @Test
    void parserIgnoresStatusOnlyPayloads() {
        String statusOnly = "{\"entry\":[{\"changes\":[{\"value\":{\"statuses\":[{\"id\":\"x\",\"status\":\"read\"}]}}]}]}";
        assertThat(new WhatsAppPayloadParser(new ObjectMapper()).parse(statusOnly)).isEmpty();
    }

    @Test
    void gatewaySendsTheCloudApiRequest() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var props = new WhatsAppProperties(true, "555", "tok", "verify", "secret", "v21.0", "https://graph.facebook.com");

        server.expect(requestTo("https://graph.facebook.com/v21.0/555/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer tok"))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("94772348812"))
                .andExpect(jsonPath("$.text.body").value("Hello Kasun"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        new WhatsAppCloudGateway(builder, props)
                .send(new MessagingGateway.OutboundMessage("c1", "+94 77 234 8812", "Hello Kasun"));
        server.verify();
    }

    @Test
    void signatureMustMatchWhenASecretIsSet() {
        var props = new WhatsAppProperties(true, "1", "t", "v", "secret", "v21.0", "https://graph.facebook.com");
        var verifier = new WhatsAppSignatureVerifier(props, new AppProperties(null, null, null, null, null, new AppProperties.Dev(false)));
        String good = "sha256=" + WhatsAppSignatureVerifier.sign(PAYLOAD, "secret");

        assertThat(verifier.isValid(PAYLOAD, good)).isTrue();
        assertThat(verifier.isValid(PAYLOAD, "sha256=deadbeef")).isFalse();
        assertThat(verifier.isValid(PAYLOAD, null)).isFalse();
    }
}
