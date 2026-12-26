package com.propsell.domain.model;

public record WorkflowSettings(boolean pauseOnHuman, boolean quietHours, boolean optimizedTiming) {

    public static WorkflowSettings defaults() {
        return new WorkflowSettings(true, true, false);
    }
}
