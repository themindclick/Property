package com.propsell.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The conversation aggregate: the buyer, their messages, the profile the AI built and the activity timeline.
 * Messages and activity are append only and kept in chronological order.
 */
public class Conversation {

    public static final String WEB_VISITOR = "Website visitor";
    public static final String WHATSAPP_BUYER = "WhatsApp buyer";

    private final String id;
    private final Channel channel;
    private final String externalId; // WhatsApp wa_id (digits) or the website chat session id
    private String name;
    private String phone;
    private Urgency urgency = Urgency.COLD;
    private int buyIntent;
    private String propertyInterest = "";
    private boolean unread;
    private boolean aiActive = true;
    private Instant startedAt;
    private Instant lastMessageAt;
    private Instant lastBuyerMessageAt;
    private int followUpsSent;
    private final List<Message> messages = new ArrayList<>();
    private final List<ActivityEntry> activity = new ArrayList<>();
    private List<ProfileEntry> profile = new ArrayList<>();
    private List<ListingMatch> listings = new ArrayList<>();

    public Conversation(String id, Channel channel, String externalId, String name, String phone, Instant startedAt) {
        this.id = id;
        this.channel = channel;
        this.externalId = externalId;
        this.name = name;
        this.phone = phone;
        this.startedAt = startedAt;
    }

    public static Conversation start(Channel channel, String externalId, String name, String phone, Instant now) {
        return new Conversation(UUID.randomUUID().toString(), channel, externalId, name, phone, now);
    }

    /** A deep copy, so an in memory store behaves like a real database (changes only count after save). */
    public Conversation copy() {
        Conversation c = new Conversation(id, channel, externalId, name, phone, startedAt);
        c.urgency = urgency;
        c.buyIntent = buyIntent;
        c.propertyInterest = propertyInterest;
        c.unread = unread;
        c.aiActive = aiActive;
        c.lastMessageAt = lastMessageAt;
        c.lastBuyerMessageAt = lastBuyerMessageAt;
        c.followUpsSent = followUpsSent;
        c.messages.addAll(messages);
        c.activity.addAll(activity);
        c.profile = new ArrayList<>(profile);
        c.listings = new ArrayList<>(listings);
        return c;
    }

    public Message addMessage(Sender sender, String text, Instant at, DeliveryStatus status, String externalMessageId) {
        Message m = new Message(UUID.randomUUID().toString(), sender, text, at, status, externalMessageId);
        messages.add(m);
        lastMessageAt = at;
        if (sender == Sender.BUYER) {
            lastBuyerMessageAt = at;
        }
        return m;
    }

    public void replaceMessage(Message updated) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).id().equals(updated.id())) {
                messages.set(i, updated);
                return;
            }
        }
    }

    public ActivityEntry addActivity(ActivityType type, String title, String detail, Instant at) {
        ActivityEntry e = new ActivityEntry(UUID.randomUUID().toString(), type, title, detail, at);
        activity.add(e);
        return e;
    }

    /** Add a profile fact, or update it if the label already exists. */
    public void putProfile(String label, String value) {
        List<ProfileEntry> next = new ArrayList<>();
        boolean replaced = false;
        for (ProfileEntry p : profile) {
            if (p.label().equals(label)) {
                next.add(new ProfileEntry(label, value));
                replaced = true;
            } else {
                next.add(p);
            }
        }
        if (!replaced) {
            next.add(new ProfileEntry(label, value));
        }
        profile = next;
    }

    /** True while we only know the placeholder name, not the buyer's real name. */
    public boolean hasPlaceholderName() {
        return WEB_VISITOR.equals(name) || WHATSAPP_BUYER.equals(name);
    }

    /** First name for greetings; "there" when the real name is not known yet. */
    public String firstName() {
        if (name == null || name.isBlank() || hasPlaceholderName()) {
            return "there";
        }
        return name.trim().split("\\s+")[0];
    }

    public Message lastMessage() {
        return messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }

    /** True when the buyer wrote last and nobody has answered yet. */
    public boolean waitingForReply() {
        Message last = lastMessage();
        return last != null && last.sender() == Sender.BUYER;
    }

    public boolean hasAiMessage() {
        return messages.stream().anyMatch(m -> m.sender() == Sender.AI);
    }

    public String getId() { return id; }
    public Channel getChannel() { return channel; }
    public String getExternalId() { return externalId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Urgency getUrgency() { return urgency; }
    public void setUrgency(Urgency urgency) { this.urgency = urgency; }
    public int getBuyIntent() { return buyIntent; }
    public void setBuyIntent(int buyIntent) { this.buyIntent = Math.max(0, Math.min(100, buyIntent)); }
    public String getPropertyInterest() { return propertyInterest; }
    public void setPropertyInterest(String propertyInterest) { this.propertyInterest = propertyInterest == null ? "" : propertyInterest; }
    public boolean isUnread() { return unread; }
    public void setUnread(boolean unread) { this.unread = unread; }
    public boolean isAiActive() { return aiActive; }
    public void setAiActive(boolean aiActive) { this.aiActive = aiActive; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getLastMessageAt() { return lastMessageAt; }
    public void setLastMessageAt(Instant lastMessageAt) { this.lastMessageAt = lastMessageAt; }
    public Instant getLastBuyerMessageAt() { return lastBuyerMessageAt; }
    public void setLastBuyerMessageAt(Instant lastBuyerMessageAt) { this.lastBuyerMessageAt = lastBuyerMessageAt; }
    public int getFollowUpsSent() { return followUpsSent; }
    public void setFollowUpsSent(int followUpsSent) { this.followUpsSent = followUpsSent; }
    public List<Message> getMessages() { return messages; }
    public List<ActivityEntry> getActivity() { return activity; }
    public List<ProfileEntry> getProfile() { return profile; }
    public void setProfile(List<ProfileEntry> profile) { this.profile = new ArrayList<>(profile); }
    public List<ListingMatch> getListings() { return listings; }
    public void setListings(List<ListingMatch> listings) { this.listings = new ArrayList<>(listings); }
}
