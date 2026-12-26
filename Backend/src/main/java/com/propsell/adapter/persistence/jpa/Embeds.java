package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.util.Objects;

/** Small value classes stored as rows of the child tables (messages, activity, profile, listings, steps). */
final class Embeds {
    private Embeds() {
    }

    @Embeddable
    static class MessageEmb {
        @Column(name = "message_id", nullable = false)
        String messageId;
        @Column(nullable = false)
        String sender;
        @Column(name = "body", nullable = false, length = 4096)
        String body;
        @Column(name = "sent_at", nullable = false)
        Instant sentAt;
        @Column(nullable = false)
        String status;
        @Column(name = "external_id")
        String externalId;

        protected MessageEmb() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof MessageEmb m && Objects.equals(messageId, m.messageId) && Objects.equals(status, m.status)
                    && Objects.equals(body, m.body) && Objects.equals(sender, m.sender)
                    && Objects.equals(sentAt, m.sentAt) && Objects.equals(externalId, m.externalId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(messageId, status);
        }
    }

    @Embeddable
    static class ActivityEmb {
        @Column(name = "activity_id", nullable = false)
        String activityId;
        @Column(name = "activity_type", nullable = false)
        String type;
        @Column(nullable = false)
        String title;
        @Column(nullable = false, length = 1000)
        String detail;
        @Column(name = "created_at", nullable = false)
        Instant createdAt;

        protected ActivityEmb() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ActivityEmb a && Objects.equals(activityId, a.activityId);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(activityId);
        }
    }

    @Embeddable
    static class ProfileEmb {
        @Column(nullable = false)
        String label;
        @Column(name = "entry_value", nullable = false)
        String entryValue;

        protected ProfileEmb() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ProfileEmb p && Objects.equals(label, p.label) && Objects.equals(entryValue, p.entryValue);
        }

        @Override
        public int hashCode() {
            return Objects.hash(label, entryValue);
        }
    }

    @Embeddable
    static class ListingEmb {
        @Column(name = "property_id", nullable = false)
        String propertyId;
        @Column(name = "match_score", nullable = false)
        int matchScore;

        protected ListingEmb() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ListingEmb l && Objects.equals(propertyId, l.propertyId) && matchScore == l.matchScore;
        }

        @Override
        public int hashCode() {
            return Objects.hash(propertyId, matchScore);
        }
    }

    @Embeddable
    static class StepEmb {
        @Column(name = "step_id", nullable = false)
        String stepId;
        @Column(nullable = false)
        String kind;
        @Column(nullable = false)
        String title;
        @Column(nullable = false, length = 1000)
        String description;
        @Column(nullable = false)
        String stat;
        @Column(nullable = false)
        boolean enabled;
        @Column(name = "wait_days", nullable = false)
        int waitDays;
        @Column(name = "is_trigger", nullable = false)
        boolean trigger;

        protected StepEmb() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof StepEmb s && Objects.equals(stepId, s.stepId) && Objects.equals(kind, s.kind)
                    && Objects.equals(title, s.title) && Objects.equals(description, s.description)
                    && Objects.equals(stat, s.stat) && enabled == s.enabled && waitDays == s.waitDays && trigger == s.trigger;
        }

        @Override
        public int hashCode() {
            return Objects.hash(stepId, kind, title);
        }
    }
}
