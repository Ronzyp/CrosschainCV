package com.demo.relayer.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.jobs", name = "enabled", havingValue = "true")
public class ChainEventBackfillJob {

    @Scheduled(cron = "${app.jobs.chain-event-backfill-cron:0 */1 * * * *}")
    public void run() {
        log.info("ChainEventBackfillJob placeholder triggered. Implement RPC receipt/log/proof backfill here.");
    }
}
