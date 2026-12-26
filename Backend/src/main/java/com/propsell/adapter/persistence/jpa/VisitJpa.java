package com.propsell.adapter.persistence.jpa;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface VisitJpa extends JpaRepository<VisitEntity, String> {
    List<VisitEntity> findByVisitDateBetweenOrderByVisitDateAscVisitTimeAsc(LocalDate from, LocalDate to);

    List<VisitEntity> findAllByOrderByVisitDateAscVisitTimeAsc();

    Optional<VisitEntity> findByVisitDateAndVisitTime(LocalDate date, LocalTime time);
}
