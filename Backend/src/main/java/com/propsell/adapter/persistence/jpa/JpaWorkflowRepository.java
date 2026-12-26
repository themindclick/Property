package com.propsell.adapter.persistence.jpa;

import com.propsell.domain.model.Workflow;
import com.propsell.domain.model.WorkflowDefinition;
import com.propsell.domain.model.WorkflowSettings;
import com.propsell.domain.model.WorkflowStep;
import com.propsell.domain.port.WorkflowRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@ConditionalOnProperty(name = "propsell.persistence", havingValue = "jpa", matchIfMissing = true)
class JpaWorkflowRepository implements WorkflowRepository {

    private final WorkflowJpa jpa;

    JpaWorkflowRepository(WorkflowJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Workflow> find() {
        return jpa.findAll().stream().findFirst().map(JpaWorkflowRepository::toDomain);
    }

    @Override
    public Workflow save(Workflow w) {
        WorkflowEntity e = jpa.findById(w.getId()).orElseGet(WorkflowEntity::new);
        e.id = w.getId();
        e.name = w.getName();
        e.lastEditedAt = w.getLastEditedAt();
        e.publishedAt = w.getPublishedAt();
        WorkflowSettings d = w.getDraft().settings();
        e.draftPauseOnHuman = d.pauseOnHuman();
        e.draftQuietHours = d.quietHours();
        e.draftOptimizedTiming = d.optimizedTiming();
        WorkflowSettings p = w.getPublished().settings();
        e.pubPauseOnHuman = p.pauseOnHuman();
        e.pubQuietHours = p.quietHours();
        e.pubOptimizedTiming = p.optimizedTiming();
        replace(e.draftSteps, w.getDraft().steps());
        replace(e.publishedSteps, w.getPublished().steps());
        jpa.saveAndFlush(e);
        return w;
    }

    private static void replace(List<Embeds.StepEmb> target, List<WorkflowStep> steps) {
        List<Embeds.StepEmb> next = new ArrayList<>();
        for (WorkflowStep s : steps) {
            Embeds.StepEmb x = new Embeds.StepEmb();
            x.stepId = s.id();
            x.kind = s.kind();
            x.title = s.title();
            x.description = s.description();
            x.stat = s.stat();
            x.enabled = s.enabled();
            x.waitDays = s.waitDays();
            x.trigger = s.trigger();
            next.add(x);
        }
        for (int i = 0; i < next.size(); i++) {
            if (i < target.size()) {
                if (!target.get(i).equals(next.get(i))) {
                    target.set(i, next.get(i));
                }
            } else {
                target.add(next.get(i));
            }
        }
        while (target.size() > next.size()) {
            target.remove(target.size() - 1);
        }
    }

    private static Workflow toDomain(WorkflowEntity e) {
        WorkflowDefinition draft = new WorkflowDefinition(steps(e.draftSteps),
                new WorkflowSettings(e.draftPauseOnHuman, e.draftQuietHours, e.draftOptimizedTiming));
        WorkflowDefinition published = new WorkflowDefinition(steps(e.publishedSteps),
                new WorkflowSettings(e.pubPauseOnHuman, e.pubQuietHours, e.pubOptimizedTiming));
        return new Workflow(e.id, e.name, draft, published, e.lastEditedAt, e.publishedAt);
    }

    private static List<WorkflowStep> steps(List<Embeds.StepEmb> list) {
        List<WorkflowStep> out = new ArrayList<>();
        for (Embeds.StepEmb s : list) {
            out.add(new WorkflowStep(s.stepId, s.kind, s.title, s.description, s.stat, s.enabled, s.waitDays, s.trigger));
        }
        return out;
    }
}
