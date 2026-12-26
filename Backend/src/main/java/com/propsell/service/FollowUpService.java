package com.propsell.service;

import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Workflow;
import com.propsell.domain.model.WorkflowDefinition;
import com.propsell.domain.model.WorkflowStep;
import com.propsell.domain.port.ConversationRepository;
import com.propsell.domain.port.PropertyRepository;
import com.propsell.domain.port.WorkflowRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Runs the PUBLISHED workflow: when a buyer has been quiet long enough, send the next follow up step.
 * Called by FollowUpScheduler every minute (when enabled), or by a test.
 */
@Service
public class FollowUpService {

    private static final Logger log = LoggerFactory.getLogger(FollowUpService.class);
    private static final int QUIET_FROM_HOUR = 20; // no messages from 20:00
    private static final int QUIET_UNTIL_HOUR = 8; // until 08:00

    private final WorkflowRepository workflows;
    private final ConversationRepository conversations;
    private final PropertyRepository properties;
    private final OutboundDispatcher dispatcher;
    private final Clock clock;

    public FollowUpService(WorkflowRepository workflows, ConversationRepository conversations,
                           PropertyRepository properties, OutboundDispatcher dispatcher, Clock clock) {
        this.workflows = workflows;
        this.conversations = conversations;
        this.properties = properties;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    /** @return how many follow ups were sent */
    public int runDue() {
        Workflow workflow = workflows.find().orElse(null);
        if (workflow == null) {
            return 0;
        }
        WorkflowDefinition live = workflow.getPublished();
        List<WorkflowStep> sequence = live.steps().stream().filter(s -> s.enabled() && !s.trigger()).toList();
        Instant now = clock.instant();
        if (sequence.isEmpty() || (live.settings().quietHours() && isQuietHour(now))) {
            return 0;
        }
        int sent = 0;
        for (Conversation c : conversations.findAll()) {
            if (sendIfDue(c, sequence, live, now)) {
                sent++;
            }
        }
        if (sent > 0) {
            log.info("Sent {} follow up message(s)", sent);
        }
        return sent;
    }

    private boolean sendIfDue(Conversation c, List<WorkflowStep> sequence, WorkflowDefinition live, Instant now) {
        if (!c.isAiActive() && live.settings().pauseOnHuman()) {
            return false;
        }
        int index = c.getFollowUpsSent();
        Message last = c.lastMessage();
        if (index >= sequence.size() || last == null || last.sender() == Sender.BUYER) {
            return false; // finished the sequence, or the buyer is waiting for a human or the AI to answer
        }
        WorkflowStep step = sequence.get(index);
        if (now.isBefore(c.getLastMessageAt().plus(Duration.ofDays(step.waitDays())))) {
            return false;
        }
        String text = compose(step, c);
        Message m = c.addMessage(Sender.AI, text, now, DeliveryStatus.SENT, null);
        if (!dispatcher.dispatch(c, text)) {
            c.replaceMessage(m.withStatus(DeliveryStatus.FAILED));
        }
        c.setFollowUpsSent(index + 1);
        c.addActivity(ActivityType.AI, "Follow up sent: " + step.title(), "Automation rule", now);
        conversations.save(c);
        return true;
    }

    private boolean isQuietHour(Instant now) {
        int hour = now.atZone(clock.getZone()).getHour();
        return hour >= QUIET_FROM_HOUR || hour < QUIET_UNTIL_HOUR;
    }

    String compose(WorkflowStep step, Conversation c) {
        String first = c.firstName();
        boolean known = !c.getPropertyInterest().isBlank();
        String interest = known ? c.getPropertyInterest() : "your property search";
        return switch (step.kind()) {
            case "ai" -> "Hi " + first + ", how did you find " + (known ? interest : "the property we discussed")
                    + "? If anything about price, location or timing is a concern, tell me and I will help.";
            case "listings" -> "Hi " + first + ", here are a few listings that may suit you: " + suggestions(c)
                    + ". Would you like details on any of them?";
            case "visit" -> "Hi " + first + ", would you like to book a site visit? We have slots at "
                    + VisitService.TIME_SLOTS.stream().map(Object::toString).collect(Collectors.joining(", ")) + ".";
            default -> "Hi " + first + ", just checking in. Is there anything I can help you with about " + interest + "?";
        };
    }

    private String suggestions(Conversation c) {
        List<Property> all = properties.findAll();
        List<Property> picks = c.getListings().stream()
                .map(l -> all.stream().filter(p -> p.id().equals(l.propertyId())).findFirst().orElse(null))
                .filter(java.util.Objects::nonNull).limit(2).toList();
        if (picks.isEmpty()) {
            picks = all.stream().limit(2).toList();
        }
        return picks.stream().map(p -> p.title() + " (" + p.priceLabel() + ")").collect(Collectors.joining(", "));
    }
}
