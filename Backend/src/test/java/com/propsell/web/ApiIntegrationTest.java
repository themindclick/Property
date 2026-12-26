package com.propsell.web;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Starts the real app (Flyway migrations, JPA adapters, H2 in PostgreSQL mode) and calls the HTTP API. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {"propsell.whatsapp.verifyToken=letmein", "spring.datasource.url=jdbc:h2:mem:itest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void seededPropertiesAreListed() throws Exception {
        mvc.perform(get("/api/properties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(8)))
                .andExpect(jsonPath("$[?(@.id=='PS-1044')]").exists());
    }

    @Test
    void propertyCreateValidatesAndStores() throws Exception {
        mvc.perform(post("/api/properties").contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"house\",\"title\":\"\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.title").exists());

        String body = "{\"type\":\"land\",\"title\":\"Test Plot\",\"location\":\"Kandy\",\"priceM\":5.5,\"perches\":10}";
        mvc.perform(post("/api/properties").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Test Plot")))
                .andExpect(jsonPath("$.perches", is(10.0)));
    }

    @Test
    void whatsAppWebhookVerificationAndMessageFlow() throws Exception {
        mvc.perform(get("/webhooks/whatsapp").param("hub.mode", "subscribe").param("hub.verify_token", "letmein").param("hub.challenge", "42"))
                .andExpect(status().isOk()).andExpect(content().string("42"));
        mvc.perform(get("/webhooks/whatsapp").param("hub.mode", "subscribe").param("hub.verify_token", "wrong").param("hub.challenge", "42"))
                .andExpect(status().isForbidden());

        String payload = "{\"entry\":[{\"changes\":[{\"value\":{\"contacts\":[{\"profile\":{\"name\":\"Test Buyer\"},\"wa_id\":\"94779998888\"}],"
                + "\"messages\":[{\"from\":\"94779998888\",\"id\":\"wamid.IT1\",\"type\":\"text\",\"text\":{\"body\":\"Is the Kottawa land available?\"}}]}}]}]}";
        mvc.perform(post("/webhooks/whatsapp").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk());

        mvc.perform(get("/api/conversations").param("q", "Test Buyer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].messages", hasSize(2)))
                .andExpect(jsonPath("$[0].messages[1].from", is("ai")));
    }

    @Test
    void visitSlotCannotBeBookedTwice() throws Exception {
        String body = "{\"buyerId\":\"c1\",\"property\":\"Horizon Plot\",\"date\":\"2030-01-07\",\"time\":\"12:00\"}";
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
    }

    @Test
    void workflowCanBeSavedAndPublished() throws Exception {
        String json = mvc.perform(get("/api/automation/workflow")).andExpect(status().isOk())
                .andExpect(jsonPath("$.steps", hasSize(3))).andReturn().getResponse().getContentAsString();
        mvc.perform(put("/api/automation/workflow").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"steps\":[{\"id\":\"s1\",\"kind\":\"whatsapp\",\"title\":\"Hello\",\"enabled\":true,\"waitDays\":0}],"
                                + "\"settings\":{\"pauseOnHuman\":true,\"quietHours\":true,\"optimizedTiming\":false}}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dirty", is(true)));
        mvc.perform(post("/api/automation/workflow/publish")).andExpect(status().isOk())
                .andExpect(jsonPath("$.dirty", is(false)));
    }

    @Test
    void dashboardAndAiToolsRespond() throws Exception {
        mvc.perform(get("/api/dashboard")).andExpect(status().isOk()).andExpect(jsonPath("$.stats", hasSize(4)));
        mvc.perform(post("/api/ai/extract-listing").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"3 bedroom house in Malabe LKR 32M\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.found.type", is("house")));
    }
}
