package com.propsell.config;

import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.ListingMatch;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.PropertyType;
import com.propsell.domain.model.ProfileEntry;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Urgency;
import com.propsell.domain.model.Visit;
import com.propsell.domain.model.VisitStatus;
import com.propsell.domain.port.ConversationRepository;
import com.propsell.domain.port.PropertyRepository;
import com.propsell.domain.port.VisitRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Fills an EMPTY database with the demo data from the frontend mock files.
 * It only uses the repository ports, so it works with any database. Turn off with propsell.seed.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "propsell.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final PropertyRepository properties;
    private final ConversationRepository conversations;
    private final VisitRepository visits;
    private final Clock clock;

    public DemoDataSeeder(PropertyRepository properties, ConversationRepository conversations,
                          VisitRepository visits, Clock clock) {
        this.properties = properties;
        this.conversations = conversations;
        this.visits = visits;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.findAll().isEmpty()) {
            return;
        }
        Instant now = clock.instant();
        seedProperties(now);
        seedConversations(now);
        seedVisits();
        log.info("Demo data loaded");
    }

    private void prop(Instant now, int daysAgo, String id, PropertyType t, String title, String loc, double price,
                      Integer beds, Integer baths, Double sqft, Double perches, Integer match) {
        properties.save(new Property(id, t, title, loc, price, beds, baths, sqft, perches, match, "", null,
                now.minus(Duration.ofDays(daysAgo))));
    }

    private void seedProperties(Instant now) {
        prop(now, 8, "PS-1031", PropertyType.LAND, "Nugegoda 12P Land", "Nugegoda", 14.8, null, null, null, 12.0, 98);
        prop(now, 7, "PS-1032", PropertyType.LAND, "Kottawa 10P Land", "Kottawa", 9.5, null, null, null, 10.0, 97);
        prop(now, 6, "PS-1033", PropertyType.HOUSE, "Malabe 4BR House", "Malabe", 32.0, 4, 3, 2600.0, null, 89);
        prop(now, 5, "PS-1034", PropertyType.APARTMENT, "Colombo 07 2BR Apartment", "Colombo 07", 45.0, 2, 1, 1150.0, null, 96);
        prop(now, 4, "PS-1041", PropertyType.APARTMENT, "Lakeview Residences", "Rajagiriya", 28.5, 3, 2, 1420.0, null, 94);
        prop(now, 3, "PS-1042", PropertyType.HOUSE, "Green Lane Villa", "Nugegoda", 36.0, 4, 3, 2850.0, null, 91);
        prop(now, 2, "PS-1043", PropertyType.LAND, "Horizon Plot", "Kottawa", 12.8, null, null, null, 12.5, 88);
        prop(now, 1, "PS-1044", PropertyType.HOUSE, "Cinnamon Garden Home", "Colombo 07", 85.0, 5, 4, 4100.0, null, 82);
    }

    private void seedConversations(Instant now) {
        Conversation kasun = buyer("c1", "Kasun Perera", "94772348812", Urgency.HOT, 92, "Nugegoda 12P Land · LKR 14.8M", true, true, now, 62);
        say(kasun, now, 62, Sender.BUYER, "Hi, I saw the Nugegoda land on Facebook. Is it still available? My budget is around 15 million.");
        say(kasun, now, 61, Sender.AI, "Hi Kasun! Yes, the 12 perch land in Nugegoda is available at LKR 14.8M. It's 300m from High Level Road and has clear deeds. Would you like to schedule a visit?");
        say(kasun, now, 4, Sender.BUYER, "That sounds good. I have bank loan pre-approval. Can we visit this Saturday morning?");
        say(kasun, now, 2, Sender.AGENT, "Saturday at 10:30 AM works perfectly. I'll meet you at the property and send the location shortly.");
        kasun.setAiActive(false);
        profile(kasun, "Budget", "LKR 15M", "Payment", "Bank loan · Pre-approved", "Timeline", "Within 30 days", "Preferred area", "Nugegoda · Kottawa");
        kasun.setListings(List.of(new ListingMatch("PS-1031", 98), new ListingMatch("PS-1043", 91)));
        kasun.addActivity(ActivityType.AI, "Profile enriched by AI", "Budget and financing detected", now.minus(Duration.ofMinutes(3)));
        kasun.addActivity(ActivityType.VISIT, "Site visit proposed", "Saturday, 10:30 AM", now.minus(Duration.ofMinutes(1)));
        conversations.save(kasun);

        Conversation nimali = buyer("c2", "Nimali Fernando", "94715562290", Urgency.WARM, 68, "Lakeview Residences · LKR 28.5M", true, false, now, 40);
        say(nimali, now, 40, Sender.BUYER, "Hello, is the Rajagiriya apartment still on the market?");
        say(nimali, now, 39, Sender.AI, "Hi Nimali! Yes, the 3 bedroom apartment in Rajagiriya is available at LKR 28.5M. Would you like the floor plan?");
        say(nimali, now, 12, Sender.BUYER, "I need more details about the loan.");
        profile(nimali, "Budget", "LKR 28M", "Payment", "Bank loan · Applying", "Timeline", "Within 60 days", "Preferred area", "Rajagiriya · Battaramulla");
        nimali.setListings(List.of(new ListingMatch("PS-1041", 94)));
        nimali.addActivity(ActivityType.HANDOFF, "Human takeover requested", "Loan question", now.minus(Duration.ofMinutes(12)));
        conversations.save(nimali);

        Conversation dinesh = buyer("c3", "Dinesh Silva", "94768901144", Urgency.WARM, 61, "Malabe 4BR House · LKR 32M", false, true, now, 60);
        say(dinesh, now, 60, Sender.BUYER, "Is the Malabe house still available?");
        say(dinesh, now, 59, Sender.AI, "Yes, it is! The 4 bedroom house in Malabe is listed at LKR 32M.");
        say(dinesh, now, 28, Sender.BUYER, "Is the price negotiable?");
        profile(dinesh, "Budget", "LKR 30M", "Payment", "Cash + loan", "Timeline", "Within 90 days", "Preferred area", "Malabe · Kaduwela");
        dinesh.setListings(List.of(new ListingMatch("PS-1033", 89)));
        dinesh.addActivity(ActivityType.AI, "Price objection detected", "Flagged for agent review", now.minus(Duration.ofMinutes(28)));
        conversations.save(dinesh);

        Conversation amaya = buyer("c4", "Amaya Jayasinghe", "94703117765", Urgency.COLD, 24, "Colombo 07 2BR Apartment · LKR 45M", false, true, now, 160);
        say(amaya, now, 160, Sender.BUYER, "Can you send details of the Colombo 07 apartment?");
        say(amaya, now, 159, Sender.AI, "Of course! It's a 2 bedroom, 1,150 sq ft apartment on the 14th floor at LKR 45M.");
        say(amaya, now, 130, Sender.BUYER, "Thanks, I will discuss with my family.");
        say(amaya, now, 129, Sender.AI, "Of course, take your time. I am here if you have any questions.");
        profile(amaya, "Budget", "LKR 45M", "Payment", "Not discussed", "Timeline", "Undecided", "Preferred area", "Colombo 07");
        amaya.setListings(List.of(new ListingMatch("PS-1034", 96)));
        conversations.save(amaya);

        Conversation ruwan = buyer("c5", "Ruwan Weerasinghe", "94754029981", Urgency.HOT, 88, "Kottawa 10P Land · LKR 9.5M", false, true, now, 200);
        say(ruwan, now, 200, Sender.BUYER, "I visited the Kottawa land yesterday and liked it.");
        say(ruwan, now, 199, Sender.AI, "Great to hear, Ruwan! The 10 perch plot is LKR 9.5M. Would you like to discuss next steps?");
        say(ruwan, now, 120, Sender.BUYER, "Please reserve until tomorrow.");
        profile(ruwan, "Budget", "LKR 10M", "Payment", "Cash", "Timeline", "This week", "Preferred area", "Kottawa");
        ruwan.setListings(List.of(new ListingMatch("PS-1032", 97)));
        ruwan.addActivity(ActivityType.VISIT, "Site visit completed", "Yesterday, 4:00 PM", now.minus(Duration.ofHours(20)));
        conversations.save(ruwan);
    }

    private Conversation buyer(String id, String name, String waId, Urgency urgency, int intent, String interest,
                               boolean unread, boolean ai, Instant now, int startedMinutesAgo) {
        Conversation c = new Conversation(id, Channel.WHATSAPP, waId, name, "+" + waId, now.minus(Duration.ofMinutes(startedMinutesAgo)));
        c.setUrgency(urgency);
        c.setBuyIntent(intent);
        c.setPropertyInterest(interest);
        c.setUnread(unread);
        c.setAiActive(ai);
        return c;
    }

    private static void say(Conversation c, Instant now, int minutesAgo, Sender sender, String text) {
        c.addMessage(sender, text, now.minus(Duration.ofMinutes(minutesAgo)),
                sender == Sender.BUYER ? DeliveryStatus.READ : DeliveryStatus.READ, null);
    }

    private static void profile(Conversation c, String... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            c.getProfile().add(new ProfileEntry(pairs[i], pairs[i + 1]));
        }
    }

    private void seedVisits() {
        LocalDate monday = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        visit("v1", "c3", "Dinesh Silva", "Malabe 4BR House", monday, 9, 0, VisitStatus.CONFIRMED, Urgency.COLD);
        visit("v2", "c1", "Kasun Perera", "Nugegoda 12P Land", monday, 10, 30, VisitStatus.CONFIRMED, Urgency.HOT);
        visit("v3", "c2", "Nimali Fernando", "Lakeview Residences", monday, 14, 0, VisitStatus.CONFIRMED, Urgency.WARM);
        visit("v4", "c5", "Ruwan Weerasinghe", "Kottawa 10P Land", monday.plusDays(2), 12, 0, VisitStatus.PENDING, Urgency.HOT);
        visit("v5", "c4", "Amaya Jayasinghe", "Colombo 07 2BR Apartment", monday.plusDays(4), 9, 0, VisitStatus.PENDING, Urgency.COLD);
    }

    private void visit(String id, String buyerId, String name, String property, LocalDate date, int h, int m,
                       VisitStatus status, Urgency urgency) {
        visits.save(new Visit(id, buyerId, name, property, date, LocalTime.of(h, m), status, urgency));
    }
}
