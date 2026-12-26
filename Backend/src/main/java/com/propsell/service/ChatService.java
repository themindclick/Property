package com.propsell.service;

import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.Sender;
import com.propsell.domain.port.AiAgent;
import com.propsell.domain.port.ConversationRepository;
import com.propsell.domain.port.PropertyRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * THE MAIN FLOW. A buyer message arrives (WhatsApp webhook or website chat), and this class:
 * saves it, updates the lead profile, asks the AiAgent for a reply, saves the reply and sends it out.
 *
 * It depends only on ports (ConversationRepository, AiAgent, OutboundDispatcher), so you can swap
 * the database, the AI model or the messaging channel without touching this file.
 *
 * Not @Transactional on purpose: the AI call and the outbound HTTP call can be slow, and we do not
 * want to hold a database connection open while waiting. Each repository call is its own transaction.
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final int INVENTORY_FOR_AI = 30;

    private final ConversationRepository conversations;
    private final PropertyRepository properties;
    private final AiAgent agent;
    private final LeadScorer scorer;
    private final OutboundDispatcher dispatcher;
    private final Clock clock;

    public ChatService(ConversationRepository conversations, PropertyRepository properties, AiAgent agent,
                       LeadScorer scorer, OutboundDispatcher dispatcher, Clock clock) {
        this.conversations = conversations;
        this.properties = properties;
        this.agent = agent;
        this.scorer = scorer;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    /** A message from a buyer, already translated from channel format to this simple shape. */
    public record InboundMessage(Channel channel, String externalId, String senderName,
                                 String externalMessageId, String text) {
    }

    public record ChatResult(String conversationId, List<Message> replies, boolean duplicate) {
    }

    public ChatResult handleInbound(InboundMessage in) {
        if (in.externalMessageId() != null && conversations.existsMessageWithExternalId(in.externalMessageId())) {
            log.info("Ignoring duplicate message {}", in.externalMessageId());
            return new ChatResult(null, List.of(), true);
        }
        Instant now = clock.instant();

        Conversation c = conversations.findByChannelAndExternalId(in.channel(), in.externalId())
                .orElseGet(() -> newConversation(in, now));

        if (c.hasPlaceholderName() && in.senderName() != null && !in.senderName().isBlank()) {
            c.setName(in.senderName().trim());
        }
        c.addMessage(Sender.BUYER, in.text(), now, DeliveryStatus.READ, in.externalMessageId());
        c.setUnread(true);
        c.setFollowUpsSent(0); // the buyer answered, so the follow up sequence starts over

        List<Property> inventory = inventory();
        scorer.apply(c, in.text(), inventory, now);

        List<Message> replies = new ArrayList<>();
        Message aiMessage = null;
        if (c.isAiActive()) {
            try {
                AiAgent.AgentReply reply = agent.reply(new AiAgent.AgentRequest(c, inventory));
                if (reply.text() != null && !reply.text().isBlank()) {
                    aiMessage = c.addMessage(Sender.AI, reply.text(), clock.instant(), DeliveryStatus.SENT, null);
                }
                if (reply.handoff()) {
                    c.setAiActive(false);
                    c.addActivity(ActivityType.HANDOFF, "Human takeover requested", "Needs a sales agent", clock.instant());
                }
            } catch (RuntimeException e) {
                log.error("AI agent failed, leaving the chat for a human: {}", e.getMessage());
                c.addActivity(ActivityType.HANDOFF, "AI could not reply", "Flagged for agent review", clock.instant());
            }
        }
        conversations.save(c);

        if (aiMessage != null) {
            final Message sentMessage = aiMessage;
            if (!dispatcher.dispatch(c, sentMessage.text())) {
                c.replaceMessage(sentMessage.withStatus(DeliveryStatus.FAILED));
                conversations.save(c);
            }
            replies.add(c.getMessages().stream()
                    .filter(m -> m.id().equals(sentMessage.id())).findFirst().orElse(sentMessage));
        }
        return new ChatResult(c.getId(), replies, false);
    }

    private List<Property> inventory() {
        return properties.findAll().stream()
                .sorted(Comparator.comparing(Property::createdAt).reversed())
                .limit(INVENTORY_FOR_AI)
                .toList();
    }

    private static Conversation newConversation(InboundMessage in, Instant now) {
        String name = in.senderName() != null && !in.senderName().isBlank()
                ? in.senderName().trim()
                : (in.channel() == Channel.WEB ? Conversation.WEB_VISITOR : Conversation.WHATSAPP_BUYER);
        String phone = in.channel() == Channel.WHATSAPP ? "+" + in.externalId() : null;
        return Conversation.start(in.channel(), in.externalId(), name, phone, now);
    }
}
