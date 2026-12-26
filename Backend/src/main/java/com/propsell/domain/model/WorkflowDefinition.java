package com.propsell.domain.model;

import java.util.List;

/** The steps plus the safety settings. A workflow keeps one draft and one published copy. */
public record WorkflowDefinition(List<WorkflowStep> steps, WorkflowSettings settings) {
    public WorkflowDefinition {
        steps = List.copyOf(steps);
    }
}
