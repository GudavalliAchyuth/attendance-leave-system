package com.calibo.attendance.auth.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.*;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@ConditionalOnProperty(name="ALERT_EMAILS_ENABLED", havingValue="true")
public class AlertWorker {
    private final AlertMail alerts;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(
            r -> new Thread(r, "calibo-alert-mail"));

    public AlertWorker(AlertMail alerts) { this.alerts = alerts; }

    @PostConstruct
    void start() {
        if (!alerts.ready()) {
            LoggerFactory.getLogger(AlertWorker.class).warn("Alert email disabled. Check Brevo sender, key and origin.");
            return;
        }
        executor.scheduleWithFixedDelay(this::drain, 10, 30, TimeUnit.SECONDS);
    }

    private long nextCleanup;

    private void drain() {
        try {
            if (System.currentTimeMillis() >= nextCleanup) {
                alerts.cleanUp();
                nextCleanup = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1);
            }
            for (int i=0; i<25 && !Thread.currentThread().isInterrupted(); i++) {
                if (!alerts.deliverOne()) break;
            }
        } catch (RuntimeException ex) {
            LoggerFactory.getLogger(AlertWorker.class).warn("Alert queue check failed. Check database and migrations.");
        }
    }

    @PreDestroy
    void stop() { executor.shutdownNow(); }
}
