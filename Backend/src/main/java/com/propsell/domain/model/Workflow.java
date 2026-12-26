package com.propsell.domain.model;

import java.time.Instant;

/** The lead nurture workflow. "dirty" means the draft differs from what is live. */
public class Workflow {

    private final String id;
    private String name;
    private WorkflowDefinition draft;
    private WorkflowDefinition published;
    private Instant lastEditedAt;
    private Instant publishedAt;

    public Workflow(String id, String name, WorkflowDefinition draft, WorkflowDefinition published,
                    Instant lastEditedAt, Instant publishedAt) {
        this.id = id;
        this.name = name;
        this.draft = draft;
        this.published = published;
        this.lastEditedAt = lastEditedAt;
        this.publishedAt = publishedAt;
    }

    public boolean isDirty() {
        return !draft.equals(published);
    }

    public void saveDraft(WorkflowDefinition definition, Instant now) {
        this.draft = definition;
        this.lastEditedAt = now;
    }

    public void publish(Instant now) {
        this.published = draft;
        this.publishedAt = now;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public WorkflowDefinition getDraft() { return draft; }
    public WorkflowDefinition getPublished() { return published; }
    public Instant getLastEditedAt() { return lastEditedAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
