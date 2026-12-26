package com.propsell.adapter.persistence.memory;

import com.propsell.domain.model.Workflow;
import com.propsell.domain.port.WorkflowRepository;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "memory")
public class InMemoryWorkflowRepository implements WorkflowRepository {

    private final AtomicReference<Workflow> current = new AtomicReference<>();

    @Override
    public Optional<Workflow> find() {
        return Optional.ofNullable(current.get());
    }

    @Override
    public Workflow save(Workflow workflow) {
        current.set(workflow);
        return workflow;
    }
}
