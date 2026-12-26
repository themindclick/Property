package com.propsell.adapter.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

interface PropertyJpa extends JpaRepository<PropertyEntity, String> {
}
