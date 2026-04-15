package com.demo.relayer.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.jobs", name = "enabled", havingValue = "true")
public class LifecycleMaterializeJob {

    @Scheduled(cron = "${app.jobs.lifecycle-materialize-cron:0 */2 * * * *}")
    public void run() {
        log.info("LifecycleMaterializeJob placeholder triggered. Implement raw event -> lifecycle wide table materialization here.");
    }
}
