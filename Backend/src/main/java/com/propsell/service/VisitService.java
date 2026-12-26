package com.propsell.service;

import com.propsell.domain.error.ConflictException;
import com.propsell.domain.error.NotFoundException;
import com.propsell.domain.error.ValidationException;
import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.Urgency;
import com.propsell.domain.model.Visit;
import com.propsell.domain.model.VisitStatus;
import com.propsell.domain.port.ConversationRepository;
import com.propsell.domain.port.VisitRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Site visits. Enforces the same rules as the calendar screen: fixed time slots, one visit per slot. */
@Service
public class VisitService {

    public static final List<LocalTime> TIME_SLOTS = List.of(
            LocalTime.of(9, 0), LocalTime.of(10, 30), LocalTime.of(12, 0), LocalTime.of(14, 0), LocalTime.of(16, 0));

    private final VisitRepository visits;
    private final ConversationRepository conversations;
    private final Clock clock;

    public VisitService(VisitRepository visits, ConversationRepository conversations, Clock clock) {
        this.visits = visits;
        this.conversations = conversations;
        this.clock = clock;
    }

    public record VisitDraft(String buyerId, String buyerName, String property, LocalDate date, LocalTime time,
                             String status) {
    }

    public List<Visit> list(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return visits.findAll();
        }
        LocalDate start = from == null ? LocalDate.of(1970, 1, 1) : from;
        LocalDate end = to == null ? LocalDate.of(2999, 12, 31) : to;
        return visits.findBetween(start, end);
    }

    public Visit get(String id) {
        return visits.findById(id).orElseThrow(() -> new NotFoundException("Visit", id));
    }

    public Visit create(VisitDraft d) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (d.property() == null || d.property().isBlank()) {
            errors.put("property", "Choose a property.");
        }
        if (d.date() == null) {
            errors.put("date", "Pick a date.");
        }
        if (d.time() == null) {
            errors.put("time", "Pick a time.");
        } else if (!TIME_SLOTS.contains(d.time())) {
            errors.put("time", "Pick one of the available time slots.");
        }
        Conversation buyer = null;
        if (d.buyerId() != null && !d.buyerId().isBlank()) {
            buyer = conversations.findById(d.buyerId()).orElse(null);
            if (buyer == null) {
                errors.put("buyerId", "Choose a buyer.");
            }
        } else if (d.buyerName() == null || d.buyerName().isBlank()) {
            errors.put("buyerId", "Choose a buyer.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        ensureSlotFree(d.date(), d.time(), null);

        VisitStatus status = d.status() == null || d.status().isBlank() ? VisitStatus.CONFIRMED : parseStatus(d.status());
        String name = buyer != null ? buyer.getName() : d.buyerName().trim();
        Urgency urgency = buyer != null ? buyer.getUrgency() : Urgency.COLD;
        Visit visit = visits.save(new Visit(UUID.randomUUID().toString(), buyer == null ? null : buyer.getId(),
                name, d.property().trim(), d.date(), d.time(), status, urgency));

        if (buyer != null) {
            buyer.addActivity(ActivityType.VISIT, "Site visit scheduled", d.date() + " " + d.time(), clock.instant());
            conversations.save(buyer);
        }
        return visit;
    }

    /** Partial update: any null field keeps its old value. */
    public Visit update(String id, LocalDate date, LocalTime time, String status, String property) {
        Visit old = get(id);
        LocalDate newDate = date != null ? date : old.date();
        LocalTime newTime = time != null ? time : old.time();
        if (!TIME_SLOTS.contains(newTime)) {
            throw new ValidationException("time", "Pick one of the available time slots.");
        }
        ensureSlotFree(newDate, newTime, id);
        return visits.save(new Visit(old.id(), old.buyerId(), old.buyerName(),
                property != null && !property.isBlank() ? property.trim() : old.property(),
                newDate, newTime, status != null ? parseStatus(status) : old.status(), old.urgency()));
    }

    public void delete(String id) {
        get(id);
        visits.deleteById(id);
    }

    private void ensureSlotFree(LocalDate date, LocalTime time, String ignoreId) {
        Optional<Visit> clash = visits.findByDateAndTime(date, time);
        if (clash.isPresent() && !clash.get().id().equals(ignoreId)) {
            throw new ConflictException("That time slot is already booked. Choose another.");
        }
    }

    private static VisitStatus parseStatus(String s) {
        try {
            return VisitStatus.fromValue(s);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "Status must be confirmed or pending.");
        }
    }
}
