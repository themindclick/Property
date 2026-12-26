package com.propsell.service;

import com.propsell.domain.error.ValidationException;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Workflow;
import com.propsell.domain.model.WorkflowDefinition;
import com.propsell.domain.model.WorkflowSettings;
import com.propsell.domain.model.WorkflowStep;
import com.propsell.domain.port.ConversationRepository;
import com.propsell.domain.port.VisitRepository;
import com.propsell.domain.port.WorkflowRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** The lead nurture timeline: edit a draft, then publish it so the scheduler starts using it. */
@Service
public class AutomationService {

    private static final Set<String> KINDS = Set.of("whatsapp", "ai", "listings", "visit");

    private final WorkflowRepository workflows;
    private final ConversationRepository conversations;
    private final VisitRepository visits;
    private final Clock clock;

    public AutomationService(WorkflowRepository workflows, ConversationRepository conversations,
                             VisitRepository visits, Clock clock) {
        this.workflows = workflows;
        this.conversations = conversations;
        this.visits = visits;
        this.clock = clock;
    }

    public record Stat(String label, String value) {
    }

    /** The workflow, loaded or created with the default steps the first time. */
    public Workflow getWorkflow() {
        return workflows.find().orElseGet(() -> workflows.save(defaultWorkflow()));
    }

    public Workflow saveDraft(List<WorkflowStep> steps, WorkflowSettings settings) {
        validate(steps);
        List<WorkflowStep> normalized = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            WorkflowStep s = steps.get(i);
            String id = s.id() == null || s.id().isBlank() ? "s" + UUID.randomUUID().toString().substring(0, 8) : s.id();
            // the first step is always the trigger and never waits
            normalized.add(new WorkflowStep(id, s.kind(), s.title().trim(), s.description() == null ? "" : s.description(),
                    s.stat() == null ? "" : s.stat(), s.enabled(), i == 0 ? 0 : s.waitDays(), i == 0));
        }
        Workflow w = getWorkflow();
        w.saveDraft(new WorkflowDefinition(normalized, settings), clock.instant());
        return workflows.save(w);
    }

    public Workflow publish() {
        Workflow w = getWorkflow();
        w.publish(clock.instant());
        return workflows.save(w);
    }

    /** Last 30 days numbers shown in the side card. */
    public List<Stat> last30Days() {
        Instant since = clock.instant().minus(Duration.ofDays(30));
        List<Conversation> all = conversations.findAll();
        long entered = all.stream().filter(c -> c.getStartedAt() != null && c.getStartedAt().isAfter(since)).count();
        long sent = all.stream().flatMap(c -> c.getMessages().stream())
                .filter(m -> m.sender() != Sender.BUYER && m.sentAt().isAfter(since)).count();
        long replied = all.stream().filter(c -> buyerReplies(c) >= 2).count();
        String rate = all.isEmpty() ? "0%" : String.format(java.util.Locale.US, "%.1f%%", replied * 100.0 / all.size());
        LocalDate today = LocalDate.now(clock);
        long booked = visits.findBetween(today.minusDays(30), today.plusDays(30)).size();
        return List.of(
                new Stat("Leads entered", String.valueOf(entered)),
                new Stat("Messages sent", String.valueOf(sent)),
                new Stat("Response rate", rate),
                new Stat("Visits booked", String.valueOf(booked)));
    }

    private static long buyerReplies(Conversation c) {
        return c.getMessages().stream().map(Message::sender).filter(s -> s == Sender.BUYER).count();
    }

    private static void validate(List<WorkflowStep> steps) {
        if (steps == null || steps.isEmpty()) {
            throw new ValidationException("steps", "A workflow needs at least one step.");
        }
        for (WorkflowStep s : steps) {
            if (s.title() == null || s.title().isBlank()) {
                throw new ValidationException("steps", "Every step needs a title.");
            }
            if (!KINDS.contains(s.kind())) {
                throw new ValidationException("steps", "Unknown step kind: " + s.kind());
            }
            if (s.waitDays() < 0 || s.waitDays() > 365) {
                throw new ValidationException("steps", "Wait days must be between 0 and 365.");
            }
        }
    }

    public Workflow defaultWorkflow() {
        List<WorkflowStep> steps = List.of(
                new WorkflowStep("s1", "whatsapp", "Initial WhatsApp Inquiry",
                        "AI qualifies intent, budget, preferred area and financing status.", "< 30 sec response", true, 0, true),
                new WorkflowStep("s2", "ai", "Property Feedback Follow-up",
                        "Personalized AI message asks for feedback and detects objections.", "72% reply rate", true, 2, false),
                new WorkflowStep("s3", "listings", "Dynamic Re-engagement",
                        "Shares alternate listings in similar neighborhoods within budget.", "+18% recovered", true, 11, false));
        WorkflowDefinition def = new WorkflowDefinition(steps, WorkflowSettings.defaults());
        Instant now = clock.instant();
        return new Workflow("default", "Residential Buyer · Smart Follow-up", def, def, now, now);
    }

}
