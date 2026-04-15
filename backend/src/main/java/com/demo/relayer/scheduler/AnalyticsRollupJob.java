package com.demo.relayer.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.jobs", name = "enabled", havingValue = "true")
public class AnalyticsRollupJob {

    @Scheduled(cron = "${app.jobs.analytics-rollup-cron:0 */5 * * * *}")
    public void run() {
        log.info("AnalyticsRollupJob placeholder triggered. Implement lifecycle -> hourly analytics aggregation here.");
    }
}
