package com.propsell.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** A booked site visit. Date and time are local (no timezone), like the frontend calendar. */
public record Visit(
        String id,
        String buyerId,
        String buyerName,
        String property,
        LocalDate date,
        LocalTime time,
        VisitStatus status,
        Urgency urgency) {
}
