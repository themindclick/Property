package com.propsell.adapter.persistence.memory;

import com.propsell.domain.model.Property;
import com.propsell.domain.port.PropertyRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/** Keeps properties in a Map. Used by fast tests, and as the simplest example of a repository adapter. */
@Repository
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "memory")
public class InMemoryPropertyRepository implements PropertyRepository {

    private final Map<String, Property> store = new ConcurrentHashMap<>();
    private long sequence = 1000;

    @Override
    public List<Property> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public Optional<Property> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Property save(Property property) {
        store.put(property.id(), property);
        return property;
    }

    @Override
    public void deleteById(String id) {
        store.remove(id);
    }

    @Override
    public synchronized String nextId() {
        for (String id : store.keySet()) {
            try {
                sequence = Math.max(sequence, Long.parseLong(id.replace("PS-", "")));
            } catch (NumberFormatException ignored) {
                // ids that are not PS-number do not affect the counter
            }
        }
        sequence++;
        return "PS-" + sequence;
    }
}
