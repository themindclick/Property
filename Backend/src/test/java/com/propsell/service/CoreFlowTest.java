package com.propsell.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.propsell.adapter.ai.RuleBasedAgent;
import com.propsell.adapter.persistence.memory.InMemoryConversationRepository;
import com.propsell.adapter.persistence.memory.InMemoryPropertyRepository;
import com.propsell.adapter.persistence.memory.InMemoryVisitRepository;
import com.propsell.adapter.persistence.memory.InMemoryWorkflowRepository;
import com.propsell.domain.error.ConflictException;
import com.propsell.domain.error.ValidationException;
import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Urgency;
import com.propsell.domain.model.WorkflowSettings;
import com.propsell.domain.model.WorkflowStep;
import com.propsell.domain.port.MessagingGateway;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Fast tests with no Spring and no database: the services run on the in memory adapters and a fake WhatsApp. */
class CoreFlowTest {

    static class FakeWhatsApp implements MessagingGateway {
        final List<OutboundMessage> sent = new ArrayList<>();
        boolean fail;

        public Channel channel() { return Channel.WHATSAPP; }

        public void send(OutboundMessage m) {
            if (fail) throw new RuntimeException("down");
            sent.add(m);
        }
    }

    static class TestClock extends Clock {
        Instant now = Instant.parse("2026-12-21T05:00:00Z");
        public ZoneId getZone() { return ZoneId.of("Asia/Colombo"); }
        public Clock withZone(ZoneId z) { return this; }
        public Instant instant() { return now; }
        void advance(Duration d) { now = now.plus(d); }
    }

    TestClock clock;
    InMemoryPropertyRepository properties;
    InMemoryConversationRepository conversations;
    InMemoryVisitRepository visits;
    InMemoryWorkflowRepository workflows;
    FakeWhatsApp whatsapp;
    ChatService chat;
    ConversationService inbox;
    VisitService visitService;
    AutomationService automation;
    FollowUpService followUps;
    PropertyService propertyService;

    @BeforeEach
    void setUp() {
        clock = new TestClock();
        properties = new InMemoryPropertyRepository();
        conversations = new InMemoryConversationRepository();
        visits = new InMemoryVisitRepository();
        workflows = new InMemoryWorkflowRepository();
        whatsapp = new FakeWhatsApp();
        OutboundDispatcher dispatcher = new OutboundDispatcher(List.of(whatsapp));
        propertyService = new PropertyService(properties, clock);
        chat = new ChatService(conversations, properties, new RuleBasedAgent(), new LeadScorer(), dispatcher, clock);
        inbox = new ConversationService(conversations, dispatcher, clock);
        visitService = new VisitService(visits, conversations, clock);
        automation = new AutomationService(workflows, conversations, visits, clock);
        followUps = new FollowUpService(workflows, conversations, properties, dispatcher, clock);
        propertyService.create(new PropertyDraft("land", "Horizon Plot", "Kottawa", 12.8, null, null, null, 12.5, "", null));
    }

    private ChatService.InboundMessage whatsappText(String id, String text) {
        return new ChatService.InboundMessage(Channel.WHATSAPP, "94772348812", "Kasun Perera", id, text);
    }

    @Test
    void propertyValidationMatchesTheFrontendRules() {
        assertThatThrownBy(() -> propertyService.create(new PropertyDraft("house", "", "", -1.0, null, null, null, null, null, null)))
                .isInstanceOf(ValidationException.class)
                .satisfies(e -> assertThat(((ValidationException) e).getFieldErrors())
                        .containsKeys("title", "location", "priceM", "beds", "baths", "areaSqft"));
    }

    @Test
    void buyerMessageGetsAnAiReplySentOverWhatsApp() {
        var result = chat.handleInbound(whatsappText("wamid.1", "Is the land in Kottawa still available? My budget is around 15 million."));

        assertThat(result.replies()).hasSize(1);
        assertThat(whatsapp.sent).hasSize(1);
        assertThat(whatsapp.sent.get(0).recipient()).isEqualTo("94772348812");
        Conversation c = conversations.findById(result.conversationId()).orElseThrow();
        assertThat(c.getMessages()).hasSize(2);
        assertThat(c.getProfile()).anyMatch(p -> p.label().equals("Budget") && p.value().equals("LKR 15M"));
        assertThat(c.getPropertyInterest()).startsWith("Horizon Plot");
    }

    @Test
    void duplicateWebhookDeliveryIsIgnored() {
        chat.handleInbound(whatsappText("wamid.1", "Hello"));
        var again = chat.handleInbound(whatsappText("wamid.1", "Hello"));
        assertThat(again.duplicate()).isTrue();
        assertThat(whatsapp.sent).hasSize(1);
    }

    @Test
    void humanRequestPausesTheAiUntilResumed() {
        var first = chat.handleInbound(whatsappText("wamid.1", "I need a human please"));
        Conversation c = conversations.findById(first.conversationId()).orElseThrow();
        assertThat(c.isAiActive()).isFalse();

        int before = whatsapp.sent.size();
        chat.handleInbound(whatsappText("wamid.2", "hello?"));
        assertThat(whatsapp.sent).hasSize(before);

        inbox.setAiActive(c.getId(), true);
        assertThat(conversations.findById(c.getId()).orElseThrow().isAiActive()).isTrue();
    }

    @Test
    void agentMessageGoesOutAndPausesTheAi() {
        var r = chat.handleInbound(whatsappText("wamid.1", "Hi, is the Kottawa land available?"));
        Conversation c = inbox.sendAgentMessage(r.conversationId(), "  Hi, Sahan here  ");
        assertThat(c.isAiActive()).isFalse();
        assertThat(whatsapp.sent.get(whatsapp.sent.size() - 1).text()).isEqualTo("Hi, Sahan here");
    }

    @Test
    void failedSendIsMarkedFailed() {
        var r = chat.handleInbound(whatsappText("wamid.1", "Hello"));
        whatsapp.fail = true;
        Conversation c = inbox.sendAgentMessage(r.conversationId(), "will fail");
        assertThat(c.lastMessage().status()).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void visitAndLoanMessageBecomesHotAndOffersSlots() {
        chat.handleInbound(whatsappText("wamid.1", "Is the land in Kottawa available? My budget is around 15 million."));
        var r = chat.handleInbound(whatsappText("wamid.2", "Can we visit this Saturday? I have a bank loan pre-approved."));
        assertThat(r.replies().get(0).text()).contains("10:30");
        assertThat(conversations.findById(r.conversationId()).orElseThrow().getUrgency()).isEqualTo(Urgency.HOT);
    }

    @Test
    void visitsRejectDoubleBookingAndBadSlots() {
        var r = chat.handleInbound(whatsappText("wamid.1", "Hello"));
        LocalDate day = LocalDate.of(2026, 12, 22);
        visitService.create(new VisitService.VisitDraft(r.conversationId(), null, "Horizon Plot", day, LocalTime.of(10, 30), null));

        assertThatThrownBy(() -> visitService.create(new VisitService.VisitDraft(r.conversationId(), null, "X", day, LocalTime.of(10, 30), null)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> visitService.create(new VisitService.VisitDraft(r.conversationId(), null, "X", day, LocalTime.of(11, 0), null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void workflowDraftPublishAndFollowUp() {
        var wf = automation.getWorkflow();
        assertThat(wf.isDirty()).isFalse();

        List<WorkflowStep> steps = new ArrayList<>(wf.getDraft().steps());
        wf = automation.saveDraft(steps, new WorkflowSettings(true, false, false));
        assertThat(wf.isDirty()).isTrue();
        automation.publish();
        assertThat(automation.getWorkflow().isDirty()).isFalse();

        var web = chat.handleInbound(new ChatService.InboundMessage(Channel.WEB, "session-12345", null, null, "hello"));
        assertThat(followUps.runDue()).isZero();
        clock.advance(Duration.ofDays(3));
        assertThat(followUps.runDue()).isEqualTo(1);
        Conversation c = conversations.findById(web.conversationId()).orElseThrow();
        assertThat(c.getFollowUpsSent()).isEqualTo(1);
        assertThat(c.lastMessage().sender()).isEqualTo(Sender.AI);
    }

    @Test
    void extractorReadsAPastedListing() {
        var e = new ListingExtractor().extract("3 bedroom 2 bathroom apartment in Rajagiriya, 1,420 sqft, LKR 28.5M");
        assertThat(e.found()).containsEntry("priceM", "28.5").containsEntry("type", "apartment")
                .containsEntry("beds", "3").containsEntry("location", "Rajagiriya");
    }
}
