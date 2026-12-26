package com.propsell.adapter.persistence.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workflows")
class WorkflowEntity {
    @Id
    String id;
    @Column(nullable = false)
    String name;
    @Column(name = "last_edited_at", nullable = false)
    Instant lastEditedAt;
    @Column(name = "published_at")
    Instant publishedAt;
    @Column(name = "draft_pause_on_human", nullable = false)
    boolean draftPauseOnHuman;
    @Column(name = "draft_quiet_hours", nullable = false)
    boolean draftQuietHours;
    @Column(name = "draft_optimized_timing", nullable = false)
    boolean draftOptimizedTiming;
    @Column(name = "pub_pause_on_human", nullable = false)
    boolean pubPauseOnHuman;
    @Column(name = "pub_quiet_hours", nullable = false)
    boolean pubQuietHours;
    @Column(name = "pub_optimized_timing", nullable = false)
    boolean pubOptimizedTiming;

    @ElementCollection
    @CollectionTable(name = "workflow_draft_steps", joinColumns = @JoinColumn(name = "workflow_id"))
    @OrderColumn(name = "sort_order")
    List<Embeds.StepEmb> draftSteps = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "workflow_published_steps", joinColumns = @JoinColumn(name = "workflow_id"))
    @OrderColumn(name = "sort_order")
    List<Embeds.StepEmb> publishedSteps = new ArrayList<>();

    protected WorkflowEntity() {
    }
}
