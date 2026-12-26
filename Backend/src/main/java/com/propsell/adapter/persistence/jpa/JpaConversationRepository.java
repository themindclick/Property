package com.propsell.adapter.persistence.jpa;

import com.propsell.domain.model.ActivityEntry;
import com.propsell.domain.model.ActivityType;
import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.DeliveryStatus;
import com.propsell.domain.model.ListingMatch;
import com.propsell.domain.model.Message;
import com.propsell.domain.model.ProfileEntry;
import com.propsell.domain.model.Sender;
import com.propsell.domain.model.Urgency;
import com.propsell.domain.port.ConversationRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** ADAPTER: stores conversations (and their messages, activity, profile) in a SQL database through JPA. */
@Repository
@Transactional
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "jpa", matchIfMissing = true)
class JpaConversationRepository implements ConversationRepository {

    private final ConversationJpa jpa;

    JpaConversationRepository(ConversationJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Conversation> findAll() {
        return jpa.findAll().stream().map(JpaConversationRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Conversation> findById(String id) {
        return jpa.findById(id).map(JpaConversationRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Conversation> findByChannelAndExternalId(Channel channel, String externalId) {
        return jpa.findByChannelAndExternalId(channel.name(), externalId).map(JpaConversationRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsMessageWithExternalId(String externalMessageId) {
        return jpa.countMessagesByExternalId(externalMessageId) > 0;
    }

    @Override
    public Conversation save(Conversation c) {
        ConversationEntity e = jpa.findById(c.getId()).orElseGet(ConversationEntity::new);
        e.id = c.getId();
        e.channel = c.getChannel().name();
        e.externalId = c.getExternalId();
        e.name = c.getName();
        e.phone = c.getPhone();
        e.urgency = c.getUrgency().value();
        e.buyIntent = c.getBuyIntent();
        e.propertyInterest = c.getPropertyInterest();
        e.unread = c.isUnread();
        e.aiActive = c.isAiActive();
        e.startedAt = c.getStartedAt();
        e.lastMessageAt = c.getLastMessageAt();
        e.lastBuyerMessageAt = c.getLastBuyerMessageAt();
        e.followUpsSent = c.getFollowUpsSent();
        sync(e.messages, c.getMessages(), JpaConversationRepository::toEmb);
        sync(e.activity, c.getActivity(), JpaConversationRepository::toEmb);
        sync(e.profile, c.getProfile(), JpaConversationRepository::toEmb);
        sync(e.listings, c.getListings(), JpaConversationRepository::toEmb);
        jpa.saveAndFlush(e);
        return c;
    }

    /** Make the entity list equal to the wanted list, changing as few rows as possible (index by index). */
    private static <E, D> void sync(List<E> target, List<D> wanted, Function<D, E> mapper) {
        for (int i = 0; i < wanted.size(); i++) {
            E next = mapper.apply(wanted.get(i));
            if (i < target.size()) {
                if (!target.get(i).equals(next)) {
                    target.set(i, next);
                }
            } else {
                target.add(next);
            }
        }
        while (target.size() > wanted.size()) {
            target.remove(target.size() - 1);
        }
    }

    private static Embeds.MessageEmb toEmb(Message m) {
        Embeds.MessageEmb x = new Embeds.MessageEmb();
        x.messageId = m.id();
        x.sender = m.sender().value();
        x.body = m.text();
        x.sentAt = m.sentAt();
        x.status = m.status().value();
        x.externalId = m.externalId();
        return x;
    }

    private static Embeds.ActivityEmb toEmb(ActivityEntry a) {
        Embeds.ActivityEmb x = new Embeds.ActivityEmb();
        x.activityId = a.id();
        x.type = a.type().value();
        x.title = a.title();
        x.detail = a.detail() == null ? "" : a.detail();
        x.createdAt = a.createdAt();
        return x;
    }

    private static Embeds.ProfileEmb toEmb(ProfileEntry p) {
        Embeds.ProfileEmb x = new Embeds.ProfileEmb();
        x.label = p.label();
        x.entryValue = p.value();
        return x;
    }

    private static Embeds.ListingEmb toEmb(ListingMatch l) {
        Embeds.ListingEmb x = new Embeds.ListingEmb();
        x.propertyId = l.propertyId();
        x.matchScore = l.match();
        return x;
    }

    private static Conversation toDomain(ConversationEntity e) {
        Conversation c = new Conversation(e.id, Channel.valueOf(e.channel), e.externalId, e.name, e.phone, e.startedAt);
        c.setUrgency(Urgency.fromValue(e.urgency));
        c.setBuyIntent(e.buyIntent);
        c.setPropertyInterest(e.propertyInterest);
        c.setUnread(e.unread);
        c.setAiActive(e.aiActive);
        c.setLastMessageAt(e.lastMessageAt);
        c.setLastBuyerMessageAt(e.lastBuyerMessageAt);
        c.setFollowUpsSent(e.followUpsSent);
        for (Embeds.MessageEmb m : e.messages) {
            c.getMessages().add(new Message(m.messageId, Sender.valueOf(m.sender.toUpperCase()), m.body, m.sentAt,
                    DeliveryStatus.valueOf(m.status.toUpperCase()), m.externalId));
        }
        for (Embeds.ActivityEmb a : e.activity) {
            c.getActivity().add(new ActivityEntry(a.activityId, ActivityType.valueOf(a.type.toUpperCase()), a.title, a.detail, a.createdAt));
        }
        List<ProfileEntry> profile = new ArrayList<>();
        e.profile.forEach(p -> profile.add(new ProfileEntry(p.label, p.entryValue)));
        c.setProfile(profile);
        List<ListingMatch> listings = new ArrayList<>();
        e.listings.forEach(l -> listings.add(new ListingMatch(l.propertyId, l.matchScore)));
        c.setListings(listings);
        return c;
    }
}
