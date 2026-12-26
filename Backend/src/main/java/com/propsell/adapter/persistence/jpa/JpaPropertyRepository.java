package com.propsell.adapter.persistence.jpa;

import com.propsell.domain.model.Property;
import com.propsell.domain.model.PropertyType;
import com.propsell.domain.port.PropertyRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** ADAPTER: stores properties in any SQL database through JPA (PostgreSQL by default on the postgres profile). */
@Repository
@Transactional
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "jpa", matchIfMissing = true)
class JpaPropertyRepository implements PropertyRepository {

    private static final String COUNTER = "property";

    private final PropertyJpa jpa;
    private final IdCounterJpa counters;

    JpaPropertyRepository(PropertyJpa jpa, IdCounterJpa counters) {
        this.jpa = jpa;
        this.counters = counters;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Property> findAll() {
        return jpa.findAll().stream().map(JpaPropertyRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Property> findById(String id) {
        return jpa.findById(id).map(JpaPropertyRepository::toDomain);
    }

    @Override
    public Property save(Property p) {
        PropertyEntity e = jpa.findById(p.id()).orElseGet(PropertyEntity::new);
        e.id = p.id();
        e.type = p.type().value();
        e.title = p.title();
        e.location = p.location();
        e.priceM = p.priceM();
        e.beds = p.beds();
        e.baths = p.baths();
        e.areaSqft = p.areaSqft();
        e.perches = p.perches();
        e.aiMatch = p.aiMatch();
        e.description = p.description();
        e.image = p.image();
        e.createdAt = p.createdAt();
        jpa.save(e);
        return p;
    }

    @Override
    public void deleteById(String id) {
        jpa.deleteById(id);
    }

    /** Takes a row lock on the counter so two requests can never get the same id. Works on every SQL database. */
    @Override
    public String nextId() {
        IdCounterEntity counter = counters.lockByName(COUNTER).orElseGet(() -> new IdCounterEntity(COUNTER, 1001));
        long value = counter.nextValue;
        counter.nextValue = value + 1;
        counters.save(counter);
        return "PS-" + value;
    }

    private static Property toDomain(PropertyEntity e) {
        return new Property(e.id, PropertyType.fromValue(e.type), e.title, e.location, e.priceM, e.beds, e.baths,
                e.areaSqft, e.perches, e.aiMatch, e.description == null ? "" : e.description, e.image, e.createdAt);
    }
}
