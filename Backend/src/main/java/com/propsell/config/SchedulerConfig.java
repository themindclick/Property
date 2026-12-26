package com.propsell.config;

import com.propsell.service.FollowUpService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Turns on the follow up scheduler only when propsell.automation.scheduler.enabled=true. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "propsell.automation.scheduler.enabled", havingValue = "true")
public class SchedulerConfig {

    private final FollowUpService followUps;

    public SchedulerConfig(FollowUpService followUps) {
        this.followUps = followUps;
    }

    @Scheduled(fixedDelayString = "${propsell.automation.scheduler.intervalMs:60000}", initialDelay = 30000)
    public void run() {
        followUps.runDue();
    }
}
