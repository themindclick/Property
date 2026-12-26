package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "conversations")
class ConversationEntity {
    @Id
    String id;
    @Column(nullable = false)
    String channel;
    @Column(name = "external_id", nullable = false)
    String externalId;
    @Column(nullable = false)
    String name;
    String phone;
    @Column(nullable = false)
    String urgency;
    @Column(name = "buy_intent", nullable = false)
    int buyIntent;
    @Column(name = "property_interest", nullable = false, length = 300)
    String propertyInterest;
    @Column(nullable = false)
    boolean unread;
    @Column(name = "ai_active", nullable = false)
    boolean aiActive;
    @Column(name = "started_at", nullable = false)
    Instant startedAt;
    @Column(name = "last_message_at")
    Instant lastMessageAt;
    @Column(name = "last_buyer_message_at")
    Instant lastBuyerMessageAt;
    @Column(name = "follow_ups_sent", nullable = false)
    int followUpsSent;

    @ElementCollection
    @CollectionTable(name = "messages", joinColumns = @JoinColumn(name = "conversation_id"))
    @OrderColumn(name = "sort_order")
    List<Embeds.MessageEmb> messages = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "activity", joinColumns = @JoinColumn(name = "conversation_id"))
    @OrderColumn(name = "sort_order")
    List<Embeds.ActivityEmb> activity = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "conversation_profile", joinColumns = @JoinColumn(name = "conversation_id"))
    @OrderColumn(name = "sort_order")
    List<Embeds.ProfileEmb> profile = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "conversation_listings", joinColumns = @JoinColumn(name = "conversation_id"))
    @OrderColumn(name = "sort_order")
    List<Embeds.ListingEmb> listings = new ArrayList<>();

    protected ConversationEntity() {
    }
}
