package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "visits")
class VisitEntity {
    @Id
    String id;
    @Column(name = "buyer_id")
    String buyerId;
    @Column(name = "buyer_name", nullable = false)
    String buyerName;
    @Column(name = "property_title", nullable = false)
    String propertyTitle;
    @Column(name = "visit_date", nullable = false)
    LocalDate visitDate;
    @Column(name = "visit_time", nullable = false)
    LocalTime visitTime;
    @Column(nullable = false)
    String status;
    @Column(nullable = false)
    String urgency;

    protected VisitEntity() {
    }
}
