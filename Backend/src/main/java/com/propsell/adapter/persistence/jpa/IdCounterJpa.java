package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface IdCounterJpa extends JpaRepository<IdCounterEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from IdCounterEntity c where c.name = :name")
    Optional<IdCounterEntity> lockByName(@Param("name") String name);
}
