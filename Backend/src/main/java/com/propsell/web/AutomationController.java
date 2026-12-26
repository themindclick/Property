package com.propsell.web;

import com.propsell.domain.model.WorkflowSettings;
import com.propsell.domain.model.WorkflowStep;
import com.propsell.service.AutomationService;
import com.propsell.web.dto.Dtos.SettingsDto;
import com.propsell.web.dto.Dtos.WorkflowRequest;
import com.propsell.web.dto.Dtos.WorkflowResponse;
import org.springframework.web.bind.annotation.*;

/** Automation page. Replaces src/data/automation.js. Save draft = PUT, Publish workflow = POST /publish. */
@RestController
@RequestMapping("/api/automation/workflow")
public class AutomationController {

    private final AutomationService service;
    private final Mapper mapper;

    public AutomationController(AutomationService service, Mapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    public WorkflowResponse get() {
        return mapper.workflow(service.getWorkflow(), service.last30Days());
    }

    @PutMapping
    public WorkflowResponse saveDraft(@RequestBody WorkflowRequest r) {
        var steps = r.steps() == null ? java.util.List.<WorkflowStep>of() : r.steps().stream()
                .map(s -> new WorkflowStep(s.id(), s.kind(), s.title(), s.description(), s.stat(), s.enabled(),
                        s.waitDays(), s.trigger())).toList();
        SettingsDto s = r.settings() == null ? new SettingsDto(true, true, false) : r.settings();
        service.saveDraft(steps, new WorkflowSettings(s.pauseOnHuman(), s.quietHours(), s.optimizedTiming()));
        return get();
    }

    @PostMapping("/publish")
    public WorkflowResponse publish() {
        service.publish();
        return get();
    }
}
