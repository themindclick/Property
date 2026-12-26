package com.propsell.service;

import com.propsell.domain.error.NotFoundException;
import com.propsell.domain.error.ValidationException;
import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Urgency;
import com.propsell.domain.port.ConversationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** What the sales agent does in the inbox: list chats, reply, pause or resume the AI, add notes. */
@Service
public class ConversationService {

    private final ConversationRepository conversations;
    private final OutboundDispatcher dispatcher;
    private final Clock clock;

    public ConversationService(ConversationRepository conversations, OutboundDispatcher dispatcher, Clock clock) {
        this.conversations = conversations;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    public record InboxSummary(long waiting, long active, long hot) {
    }

    public List<Conversation> list(String filter, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return conversations.findAll().stream()
                .filter(c -> !"unread".equals(filter) || c.isUnread())
                .filter(c -> !"hot".equals(filter) || c.getUrgency() == Urgency.HOT)
                .filter(c -> q.isEmpty() || matches(c, q))
                .sorted(Comparator.comparing(Conversation::getLastMessageAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private static boolean matches(Conversation c, String q) {
        Message last = c.lastMessage();
        return c.getName().toLowerCase(Locale.ROOT).contains(q)
                || c.getPropertyInterest().toLowerCase(Locale.ROOT).contains(q)
                || (last != null && last.text().toLowerCase(Locale.ROOT).contains(q));
    }

    public InboxSummary summary() {
        List<Conversation> all = conversations.findAll();
        return new InboxSummary(
                all.stream().filter(Conversation::waitingForReply).count(),
                all.size(),
                all.stream().filter(c -> c.getUrgency() == Urgency.HOT).count());
    }

    public Conversation get(String id) {
        return conversations.findById(id).orElseThrow(() -> new NotFoundException("Conversation", id));
    }

    public java.util.Optional<Conversation> findByExternal(com.propsell.domain.model.Channel channel, String externalId) {
        return conversations.findByChannelAndExternalId(channel, externalId);
    }

    public Conversation markRead(String id) {
        Conversation c = get(id);
        if (c.isUnread()) {
            c.setUnread(false);
            conversations.save(c);
        }
        return c;
    }

    public Conversation setAiActive(String id, boolean active) {
        Conversation c = get(id);
        if (c.isAiActive() == active) {
            return c;
        }
        c.setAiActive(active);
        Instant now = clock.instant();
        if (active) {
            c.addActivity(ActivityType.AI, "AI auto-reply resumed", "", now);
        } else {
            c.addActivity(ActivityType.HANDOFF, "AI paused for human takeover", "", now);
        }
        return conversations.save(c);
    }

    /** A human message. It always pauses the AI, exactly like the frontend does. */
    public Conversation sendAgentMessage(String id, String text) {
        String body = text == null ? "" : text.trim();
        if (body.isEmpty()) {
            throw new ValidationException("text", "Write a message first.");
        }
        Conversation c = get(id);
        Instant now = clock.instant();
        Message m = c.addMessage(Sender.AGENT, body, now, DeliveryStatus.SENT, null);
        if (c.isAiActive()) {
            c.setAiActive(false);
            c.addActivity(ActivityType.HANDOFF, "AI paused for human takeover", "Agent replied", now);
        }
        c.setUnread(false);
        if (!dispatcher.dispatch(c, body)) {
            c.replaceMessage(m.withStatus(DeliveryStatus.FAILED));
        }
        return conversations.save(c);
    }

    public Conversation addNote(String id, String text) {
        return addActivity(id, ActivityType.NOTE, "Internal note added", text);
    }

    public Conversation addVoiceNote(String id, String transcript) {
        return addActivity(id, ActivityType.VOICE, "Voice memo transcribed", transcript);
    }

    private Conversation addActivity(String id, ActivityType type, String title, String detail) {
        if (detail == null || detail.isBlank()) {
            throw new ValidationException("text", "Text is required.");
        }
        Conversation c = get(id);
        c.addActivity(type, title, detail.trim(), clock.instant());
        return conversations.save(c);
    }
}
