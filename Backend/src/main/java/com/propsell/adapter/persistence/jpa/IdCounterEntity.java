package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "id_counter")
class IdCounterEntity {
    @Id
    String name;
    @Column(name = "next_value", nullable = false)
    long nextValue;

    protected IdCounterEntity() {
    }

    IdCounterEntity(String name, long nextValue) {
        this.name = name;
        this.nextValue = nextValue;
    }
}
