package com.propsell.service;

import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.Urgency;
import com.propsell.domain.model.Visit;
import com.propsell.domain.model.VisitStatus;
import com.propsell.domain.port.ConversationRepository;
import com.propsell.domain.port.VisitRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Numbers for the dashboard page, calculated from the real conversations and visits. */
@Service
public class DashboardService {

    private final ConversationRepository conversations;
    private final VisitRepository visits;
    private final Clock clock;

    public DashboardService(ConversationRepository conversations, VisitRepository visits, Clock clock) {
        this.conversations = conversations;
        this.visits = visits;
        this.clock = clock;
    }

    public record StatCard(String id, String label, String value, String note, String icon, String tone) {
    }

    public record DayPoint(String day, int total, int qualified) {
    }

    public record Overview(List<StatCard> stats, List<DayPoint> thisWeek, List<DayPoint> lastWeek,
                           List<Conversation> priorityChats, long unreadChats, long upcomingVisits) {
    }

    public Overview overview() {
        List<Conversation> all = conversations.findAll();
        LocalDate today = LocalDate.now(clock);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        long hot = all.stream().filter(c -> c.getUrgency() == Urgency.HOT).count();
        long hotWaiting = all.stream().filter(c -> c.getUrgency() == Urgency.HOT && c.waitingForReply()).count();
        long unread = all.stream().filter(Conversation::isUnread).count();
        List<Visit> thisWeekVisits = visits.findBetween(monday, monday.plusDays(6));
        long pending = thisWeekVisits.stream().filter(v -> v.status() == VisitStatus.PENDING).count();
        List<Conversation> withAi = all.stream().filter(Conversation::hasAiMessage).toList();
        long answered = withAi.stream().filter(c -> !c.waitingForReply()).count();
        long pct = withAi.isEmpty() ? 0 : Math.round(answered * 100.0 / withAi.size());

        List<StatCard> stats = List.of(
                new StatCard("active-leads", "Active leads", fmt(all.size()), unread + " unread", "users", "blue"),
                new StatCard("hot-leads", "Hot leads", fmt(hot), hotWaiting + " need action", "zap", "red"),
                new StatCard("visits", "Visits this week", fmt(thisWeekVisits.size()), pending + " awaiting confirmation", "calendar", "amber"),
                new StatCard("ai-conversations", "AI conversations", fmt(withAi.size()), pct + "% answered", "sparkles", "emerald"));

        List<Conversation> priority = all.stream()
                .sorted(Comparator.comparingInt((Conversation c) -> c.getUrgency().ordinal())
                        .thenComparing(Conversation::getLastMessageAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(4).toList();

        long upcoming = visits.findBetween(today, today.plusDays(7)).size();
        return new Overview(stats, week(all, monday), week(all, monday.minusDays(7)), priority, unread, upcoming);
    }

    private List<DayPoint> week(List<Conversation> all, LocalDate monday) {
        List<DayPoint> points = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            int total = 0;
            Set<String> qualified = new HashSet<>();
            for (Conversation c : all) {
                int onDay = (int) c.getMessages().stream()
                        .filter(m -> m.sentAt().atZone(clock.getZone()).toLocalDate().equals(day)).count();
                total += onDay;
                if (onDay > 0 && c.getUrgency() == Urgency.HOT) {
                    qualified.add(c.getId());
                }
            }
            points.add(new DayPoint(day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), total, qualified.size()));
        }
        return points;
    }

    private static String fmt(long n) {
        return String.format(Locale.US, "%,d", n);
    }
}
