package com.propsell.service;

import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.ListingMatch;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.Urgency;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Updates buy intent, urgency, profile facts and matched listings from what the buyer just wrote.
 * Simple keyword rules on purpose: easy to read and change. Swap for an LLM scorer later if you want.
 */
@Component
public class LeadScorer {

    private static final Pattern BUDGET = Pattern.compile(
            "(?:budget[^0-9]{0,20}|LKR\\s*|Rs\\.?\\s*)(\\d+(?:\\.\\d+)?)\\s*(?:m\\b|mn\\b|million)", Pattern.CASE_INSENSITIVE);

    public void apply(Conversation c, String text, List<Property> inventory, Instant now) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        int score = c.getBuyIntent() == 0 ? 20 : c.getBuyIntent();
        List<String> learned = new ArrayList<>();

        if (containsAny(t, "visit", "viewing", "see the", "come and see", "saturday", "sunday")) {
            score += 30;
            learned.add("Visit interest");
        }
        if (containsAny(t, "reserve", "book it", "deposit", "advance", "ready to buy")) {
            score += 30;
            learned.add("Reservation intent");
        }
        if (containsAny(t, "pre-approved", "pre approved", "preapproved")) {
            c.putProfile("Payment", "Bank loan · Pre-approved");
            score += 10;
            learned.add("Financing detected");
        } else if (containsAny(t, "loan", "bank")) {
            c.putProfile("Payment", "Bank loan");
            score += 5;
            learned.add("Financing detected");
        } else if (t.contains("cash")) {
            c.putProfile("Payment", "Cash");
            score += 10;
            learned.add("Financing detected");
        }
        Matcher budget = BUDGET.matcher(text == null ? "" : text);
        if (budget.find()) {
            c.putProfile("Budget", "LKR " + budget.group(1) + "M");
            score += 10;
            learned.add("Budget detected");
        }
        if (containsAny(t, "this week", "tomorrow", "today", "urgent", "asap")) {
            c.putProfile("Timeline", "This week");
            score += 10;
        }
        if (containsAny(t, "price", "negotiable", "discount")) {
            score += 5;
            learned.add("Price discussion");
        }
        if (containsAny(t, "discuss with my family", "think about it", "not sure", "maybe later")) {
            score -= 10;
        }

        Property mentioned = findMentioned(t, inventory);
        if (mentioned != null) {
            c.setPropertyInterest(mentioned.title() + " · " + mentioned.priceLabel());
            c.putProfile("Preferred area", mentioned.location());
            int match = Math.min(99, 70 + score / 4);
            List<ListingMatch> next = new ArrayList<>(c.getListings());
            next.removeIf(l -> l.propertyId().equals(mentioned.id()));
            next.add(0, new ListingMatch(mentioned.id(), match));
            c.setListings(next);
        }

        c.setBuyIntent(score);
        c.setUrgency(score >= 70 ? Urgency.HOT : score >= 40 ? Urgency.WARM : Urgency.COLD);
        if (!learned.isEmpty()) {
            c.addActivity(ActivityType.AI, "Profile enriched by AI", String.join(", ", learned), now);
        }
    }

    /** First listing whose location or title the buyer mentions. */
    public static Property findMentioned(String lowerText, List<Property> inventory) {
        for (Property p : inventory) {
            if (lowerText.contains(p.location().toLowerCase(Locale.ROOT))
                    || lowerText.contains(p.title().toLowerCase(Locale.ROOT))) {
                return p;
            }
        }
        return null;
    }

    private static boolean containsAny(String text, String... needles) {
        for (String n : needles) {
            if (text.contains(n)) {
                return true;
            }
        }
        return false;
    }
}
