package com.calibo.attendance.attendance.service;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Configuration(proxyBeanMethods = false)
@Profile("!test")
@EnableScheduling
@ConditionalOnProperty(name = "attendance.reminders.enabled", matchIfMissing = true)
public class AttendanceReminderJob {
    private final AttendanceWatch watch;

    public AttendanceReminderJob(AttendanceWatch watch) {
        this.watch = watch;
    }

    @Scheduled(initialDelay = 15000, fixedDelay = 1800000)
    public void run() {
        watch.remind();
    }
}
