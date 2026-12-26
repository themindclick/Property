package com.propsell.adapter.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkflowJpa extends JpaRepository<WorkflowEntity, String> {
}
