package com.propsell.web;

import com.propsell.config.AppProperties;
import com.propsell.domain.model.ActivityEntry;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.ListingMatch;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Visit;
import com.propsell.domain.model.Workflow;
import com.propsell.domain.model.WorkflowStep;
import com.propsell.service.AutomationService;
import com.propsell.web.dto.Dtos.*;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Converts domain objects to the JSON shapes. All display formatting (times, initials, colours) lives here. */
@Component
public class Mapper {

    private static final String[] TONES = {"indigo", "rose", "amber", "cyan", "emerald"};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH);

    private final Clock clock;
    private final AppProperties props;

    public Mapper(Clock clock, AppProperties props) {
        this.clock = clock;
        this.props = props;
    }

    // ---- properties
    public PropertyResponse property(Property p) {
        return new PropertyResponse(p.id(), p.type().value(), p.title(), p.location(), p.priceM(), p.beds(), p.baths(),
                p.areaSqft(), p.perches(), p.aiMatch(), p.description(), p.image(), p.createdAt().toEpochMilli());
    }

    // ---- conversations
    public ConversationResponse conversation(Conversation c, Map<String, Property> propertiesById) {
        Instant now = clock.instant();
        Message last = c.lastMessage();
        Instant seen = c.getLastBuyerMessageAt();
        boolean online = seen != null && Duration.between(seen, now).toMinutes() < 2;
        String lastSeen = seen == null ? "not seen yet"
                : online ? "last seen now" : "last seen " + shortAgo(seen, now) + " ago";

        List<MessageDto> messages = c.getMessages().stream().map(this::message).toList();
        List<ListingDto> listings = new ArrayList<>();
        for (ListingMatch l : c.getListings()) {
            Property p = propertiesById.get(l.propertyId());
            if (p != null) {
                listings.add(new ListingDto(p.id(), p.title(), p.priceLabel(), l.match(), p.type().value()));
            }
        }
        List<ActivityEntry> newestFirst = new ArrayList<>(c.getActivity());
        Collections.reverse(newestFirst);
        List<ActivityDto> activity = newestFirst.stream().map(a -> new ActivityDto(a.id(), a.type().value(), a.title(),
                a.detail() == null || a.detail().isBlank() ? shortAgo(a.createdAt(), now)
                        : a.detail() + " · " + shortAgo(a.createdAt(), now))).toList();

        return new ConversationResponse(c.getId(), c.getName(), initials(c.getName()), tone(c.getName()),
                c.getPhone() == null ? "Website chat" : c.getPhone(), lastSeen, online, c.getUrgency().value(),
                c.getBuyIntent(), c.getPropertyInterest(), last == null ? "" : last.text(),
                c.getLastMessageAt() == null ? "" : shortAgo(c.getLastMessageAt(), now), c.isUnread(), c.isAiActive(),
                false, false, started(c.getStartedAt(), now), c.getChannel().name().toLowerCase(Locale.ROOT),
                messages, c.getProfile().stream().map(p -> new ProfileDto(p.label(), p.value())).toList(),
                listings, activity);
    }

    public MessageDto message(Message m) {
        return new MessageDto(m.id(), m.sender().value(), m.text(), at(m.sentAt()).format(CLOCK), m.sentAt().toString(),
                m.sender() == Sender.BUYER ? null : m.status().value());
    }

    public PriorityChatDto priority(Conversation c) {
        Message last = c.lastMessage();
        return new PriorityChatDto(c.getId(), c.getName(), initials(c.getName()), tone(c.getName()),
                last == null ? "" : last.text(), c.getUrgency().value());
    }

    // ---- visits
    public VisitResponse visit(Visit v) {
        return new VisitResponse(v.id(), v.buyerId(), v.buyerName(), v.property(), v.date().toString(),
                v.time().format(DateTimeFormatter.ofPattern("HH:mm")), v.status().value(), v.urgency().value());
    }

    // ---- automation
    public WorkflowResponse workflow(Workflow w, List<AutomationService.Stat> stats) {
        var d = w.getDraft();
        return new WorkflowResponse(w.getId(), w.getName(), d.steps().stream().map(this::step).toList(),
                new SettingsDto(d.settings().pauseOnHuman(), d.settings().quietHours(), d.settings().optimizedTiming()),
                w.getLastEditedAt().toString(), w.isDirty(), w.isDirty() ? "unpublished changes" : "live",
                stats.stream().map(s -> new StatDto(s.label(), s.value())).toList());
    }

    private StepDto step(WorkflowStep s) {
        return new StepDto(s.id(), s.kind(), s.title(), s.description(), s.stat(), s.enabled(), s.waitDays(), s.trigger());
    }

    // ---- helpers
    public UserDto user() {
        var u = props.user();
        return new UserDto(u.name(), u.firstName(), u.initials(), u.role(), u.branch());
    }

    static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String a = parts[0].isEmpty() ? "?" : parts[0].substring(0, 1);
        String b = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase(Locale.ROOT);
    }

    static String tone(String name) {
        return TONES[Math.floorMod(name.hashCode(), TONES.length)];
    }

    static String shortAgo(Instant then, Instant now) {
        long minutes = Duration.between(then, now).toMinutes();
        if (minutes < 1) {
            return "now";
        }
        if (minutes < 60) {
            return minutes + "m";
        }
        if (minutes < 60 * 24) {
            return (minutes / 60) + "h";
        }
        return (minutes / (60 * 24)) + "d";
    }

    private String started(Instant at, Instant now) {
        ZonedDateTime z = at(at);
        LocalDate today = now.atZone(clock.getZone()).toLocalDate();
        return z.toLocalDate().equals(today) ? "Today, " + z.format(CLOCK) : z.format(DAY);
    }

    private ZonedDateTime at(Instant i) {
        return i.atZone(clock.getZone());
    }
}
