package com.propsell.domain.model;

/** One step in the follow up timeline. kind is one of whatsapp, ai, listings, visit. */
public record WorkflowStep(
        String id,
        String kind,
        String title,
        String description,
        String stat,
        boolean enabled,
        int waitDays,
        boolean trigger) {
}
