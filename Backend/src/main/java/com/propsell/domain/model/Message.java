package com.propsell.domain.model;

import java.time.Instant;

/** One chat message. externalId is the id the channel gave it (WhatsApp wamid), used to ignore duplicates. */
public record Message(
        String id,
        Sender sender,
        String text,
        Instant sentAt,
        DeliveryStatus status,
        String externalId) {

    public Message withStatus(DeliveryStatus newStatus) {
        return new Message(id, sender, text, sentAt, newStatus, externalId);
    }
}
