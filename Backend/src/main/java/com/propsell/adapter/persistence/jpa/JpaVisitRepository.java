package com.propsell.adapter.persistence.jpa;

import com.propsell.domain.model.Urgency;
import com.propsell.domain.model.Visit;
import com.propsell.domain.model.VisitStatus;
import com.propsell.domain.port.VisitRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "jpa", matchIfMissing = true)
class JpaVisitRepository implements VisitRepository {

    private final VisitJpa jpa;

    JpaVisitRepository(VisitJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Visit> findBetween(LocalDate from, LocalDate to) {
        return jpa.findByVisitDateBetweenOrderByVisitDateAscVisitTimeAsc(from, to).stream()
                .map(JpaVisitRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Visit> findAll() {
        return jpa.findAllByOrderByVisitDateAscVisitTimeAsc().stream().map(JpaVisitRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Visit> findById(String id) {
        return jpa.findById(id).map(JpaVisitRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Visit> findByDateAndTime(LocalDate date, LocalTime time) {
        return jpa.findByVisitDateAndVisitTime(date, time).map(JpaVisitRepository::toDomain);
    }

    @Override
    public Visit save(Visit v) {
        VisitEntity e = jpa.findById(v.id()).orElseGet(VisitEntity::new);
        e.id = v.id();
        e.buyerId = v.buyerId();
        e.buyerName = v.buyerName();
        e.propertyTitle = v.property();
        e.visitDate = v.date();
        e.visitTime = v.time();
        e.status = v.status().value();
        e.urgency = v.urgency().value();
        jpa.saveAndFlush(e);
        return v;
    }

    @Override
    public void deleteById(String id) {
        jpa.deleteById(id);
    }

    private static Visit toDomain(VisitEntity e) {
        return new Visit(e.id, e.buyerId, e.buyerName, e.propertyTitle, e.visitDate, e.visitTime,
                VisitStatus.fromValue(e.status), Urgency.fromValue(e.urgency));
    }
}
