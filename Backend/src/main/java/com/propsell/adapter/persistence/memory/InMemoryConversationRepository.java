package com.propsell.adapter.persistence.memory;

import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.port.ConversationRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/** Stores deep copies, so it behaves like a real database: changes only count after save(). */
@Repository
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "memory")
public class InMemoryConversationRepository implements ConversationRepository {

    private final Map<String, Conversation> store = new ConcurrentHashMap<>();

    @Override
    public List<Conversation> findAll() {
        List<Conversation> copies = new ArrayList<>();
        store.values().forEach(c -> copies.add(c.copy()));
        return copies;
    }

    @Override
    public Optional<Conversation> findById(String id) {
        return Optional.ofNullable(store.get(id)).map(Conversation::copy);
    }

    @Override
    public Optional<Conversation> findByChannelAndExternalId(Channel channel, String externalId) {
        return store.values().stream()
                .filter(c -> c.getChannel() == channel && c.getExternalId().equals(externalId))
                .findFirst().map(Conversation::copy);
    }

    @Override
    public Conversation save(Conversation conversation) {
        store.put(conversation.getId(), conversation.copy());
        return conversation;
    }

    @Override
    public boolean existsMessageWithExternalId(String externalMessageId) {
        return store.values().stream().flatMap(c -> c.getMessages().stream())
                .anyMatch(m -> externalMessageId.equals(m.externalId()));
    }
}
