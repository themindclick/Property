package com.propsell.domain.port;

import com.propsell.domain.model.Visit;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** PORT: how the app stores site visits. */
public interface VisitRepository {
    /** Visits with from <= date <= to, ordered by date then time. */
    List<Visit> findBetween(LocalDate from, LocalDate to);

    List<Visit> findAll();

    Optional<Visit> findById(String id);

    Optional<Visit> findByDateAndTime(LocalDate date, LocalTime time);

    Visit save(Visit visit);

    void deleteById(String id);
}
