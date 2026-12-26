package com.propsell.domain.port;

import com.propsell.domain.model.Workflow;
import java.util.Optional;

/** PORT: how the app stores the follow up workflow. There is one workflow in this version. */
public interface WorkflowRepository {
    Optional<Workflow> find();

    Workflow save(Workflow workflow);
}
