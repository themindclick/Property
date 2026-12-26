package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "properties")
class PropertyEntity {
    @Id
    String id;
    @Column(name = "property_type", nullable = false)
    String type;
    @Column(nullable = false)
    String title;
    @Column(nullable = false)
    String location;
    @Column(name = "price_m", nullable = false)
    Double priceM;
    Integer beds;
    Integer baths;
    @Column(name = "area_sqft")
    Double areaSqft;
    Double perches;
    @Column(name = "ai_match")
    Integer aiMatch;
    @Column(length = 4000)
    String description;
    @Column(length = 2000)
    String image;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    protected PropertyEntity() {
    }
}
