package com.propsell.adapter.persistence.memory;

import com.propsell.domain.model.Visit;
import com.propsell.domain.port.VisitRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "memory")
public class InMemoryVisitRepository implements VisitRepository {

    private static final Comparator<Visit> BY_TIME = Comparator.comparing(Visit::date).thenComparing(Visit::time);
    private final Map<String, Visit> store = new ConcurrentHashMap<>();

    @Override
    public List<Visit> findBetween(LocalDate from, LocalDate to) {
        return store.values().stream()
                .filter(v -> !v.date().isBefore(from) && !v.date().isAfter(to))
                .sorted(BY_TIME).toList();
    }

    @Override
    public List<Visit> findAll() {
        return store.values().stream().sorted(BY_TIME).toList();
    }

    @Override
    public Optional<Visit> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Visit> findByDateAndTime(LocalDate date, LocalTime time) {
        return store.values().stream().filter(v -> v.date().equals(date) && v.time().equals(time)).findFirst();
    }

    @Override
    public Visit save(Visit visit) {
        store.put(visit.id(), visit);
        return visit;
    }

    @Override
    public void deleteById(String id) {
        store.remove(id);
    }
}
