package com.propsell.domain.model;

import java.time.Instant;

/** One line of the "activity" timeline shown in the inbox side panel. */
public record ActivityEntry(String id, ActivityType type, String title, String detail, Instant createdAt) {
}
