package com.calibo.attendance.auth.service;

import com.calibo.attendance.attendance.service.AttendanceRisk;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import java.time.LocalDate;
import java.util.Set;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class AlertMail {
    private final JdbcTemplate db;
    private final SystemSettingsReader settings;
    private final OtpMailer mail;
    private final String origin;
    private final boolean enabled;
    @Value("${DAILY_ATTENDANCE_EMAILS_ENABLED:true}")
    private boolean dailyEnabled;

    public boolean dailyEnabled() {
        return dailyEnabled && ready();
    }

    public void daily(long user, LocalDate day, String message) {
        if (dailyEnabled()) queue(user, day, "DAILY", "daily:" + day, message);
    }

    public AlertMail(JdbcTemplate db, SystemSettingsReader settings, OtpMailer mail,
            @Value("${PASSWORD_RESET_ORIGIN:}") String origin,
            @Value("${ALERT_EMAILS_ENABLED:false}") boolean enabled) {
        this.db = db;
        this.settings = settings;
        this.mail = mail;
        this.origin = BrevoRecovery.validate(origin.strip());
        this.enabled = enabled;
    }

    boolean ready() {
        return enabled && !origin.isEmpty() && mail.ready();
    }

    public void decision(LeaveApplication leave, LocalDate day) {
        if (!ready()) return;
        String status = leave.getStatus().name();
        if (!Set.of("APPROVED", "REJECTED").contains(status)) return;
        queue(leave.getLearner().getUser().getId(), day, status, "leave:" + leave.getId() + ":" + status,
                "Your leave request for " + leave.getFromDate() + " to " + leave.getToDate()
                + (leave.isApproved() ? " was approved." : " was rejected."));
    }

    public void trainer(long user, LocalDate day, Set<String> batches) {
        if (batches.isEmpty()) return;
        queue(user, day, "TRAINER", "trainer:" + day,
                "Please mark pending attendance for " + day + " in " + String.join(", ", batches) + ".");
    }

    public void learner(long user, LocalDate day, AttendanceRisk risk) {
        queue(user, day, risk.level(), "learner:" + day, risk.message());
    }

    // Called inside the leave transaction or the advisory-locked attendance check.
    private void queue(long user, LocalDate day, String kind, String key, String message) {
        if (!ready()) return;
        db.update("""
                INSERT INTO public.alert_email_queue(user_id, kind, event_key, event_day, recipient_digest, message)
                SELECT u.id, ?, ?, ?, sha256(convert_to(u.email,'UTF8')), ?
                FROM public.users u
                WHERE u.id=? AND u.is_active AND u.email=u.otp_email AND u.initial_password_expires_at IS NULL
                  AND u.role=? AND NOT EXISTS (
                    SELECT 1 FROM public.alert_email_queue q
                    WHERE q.user_id=u.id AND q.kind=? AND q.kind IN ('LOW','AT_RISK')
                      AND q.event_day BETWEEN ? AND ? AND q.state <> 'SKIPPED')
                ON CONFLICT (user_id,event_key) DO NOTHING
                """, kind, key, day, message, user, kind.equals("TRAINER") ? "TRAINER" : "LEARNER",
                kind, day.minusDays(6), day);
    }

    private record Alert(long id, String kind, LocalDate day, String message, String name,
                         String email, String code, boolean fresh) {}

    // Atomic claim commits before HTTP. Never automatically replay an uncertain delivery.
    boolean deliverOne() {
        if (!ready()) return false;
        var rows = db.query("""
                WITH claimed AS (
                    UPDATE public.alert_email_queue SET state='CLAIMED'
                    WHERE id=(SELECT id FROM public.alert_email_queue WHERE state='READY'
                              ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED)
                    RETURNING *
                )
                SELECT q.id,q.kind,q.event_day,q.message,u.full_name,u.email,l.learner_code,
                       q.created_at > now() - interval '24 hours'
                FROM claimed q LEFT JOIN public.users u ON u.id=q.user_id AND u.is_active
                  AND u.email=u.otp_email AND u.initial_password_expires_at IS NULL
                  AND sha256(convert_to(u.email,'UTF8'))=q.recipient_digest
                  AND u.role=CASE WHEN q.kind='TRAINER' THEN 'TRAINER' ELSE 'LEARNER' END
                LEFT JOIN public.learners l ON l.user_id=u.id
                """, (rs,i) -> new Alert(rs.getLong(1), rs.getString(2), rs.getObject(3,LocalDate.class),
                        rs.getString(4),rs.getString(5),rs.getString(6),rs.getString(7),rs.getBoolean(8)));
        if (rows.isEmpty()) return false;
        var a = rows.getFirst();
        String state = "SKIPPED";
        try {
            boolean decision = a.kind.equals("APPROVED") || a.kind.equals("REJECTED");
            if ((!a.kind.equals("DAILY") || dailyEnabled()) && a.fresh && EmailOtp.usable(a.email) && settings.isNotificationsEnabled()
                    && (decision || a.day.equals(settings.today()))) {
                send(a);
                state = "ACCEPTED";
            }
        } catch (RuntimeException failure) {
            state = "FAILED";
            LoggerFactory.getLogger(AlertMail.class).warn("Alert email failed for queue item {}", a.id);
        }
        db.update("UPDATE public.alert_email_queue SET state=?,message=NULL,recipient_digest=NULL WHERE id=?",
                state, a.id);
        return true;
    }

    void cleanUp() {
        db.update("""
                UPDATE public.alert_email_queue SET state='FAILED',message=NULL,recipient_digest=NULL
                WHERE state='CLAIMED' AND created_at < now() - interval '25 hours'
                """);
        db.update("""
                DELETE FROM public.alert_email_queue
                WHERE created_at < now() - interval '90 days' AND state <> 'READY'
                """);
    }

    private void send(Alert a) {
        String title = switch (a.kind) {
            case "APPROVED" -> "Leave approved";
            case "REJECTED" -> "Leave rejected";
            case "TRAINER" -> "Attendance still pending";
            case "DAILY" -> "Daily attendance summary";
            case "LOW" -> "Attendance below target";
            case "AT_RISK" -> "Attendance early warning";
            default -> throw new IllegalArgumentException();
        };
        String button = switch (a.kind) {
            case "TRAINER" -> "Mark attendance";
            case "LOW", "AT_RISK", "DAILY" -> "View my attendance";
            default -> "View my leave requests";
        };
        String url = origin + switch (a.kind) {
            case "TRAINER" -> "/trainer/attendance";
            case "LOW", "AT_RISK", "DAILY" -> "/learner/attendance";
            default -> "/learner/leaves";
        };
        String greeting = "Hello " + a.name + (a.code == null ? "" : " (" + a.code + ")") + ",";
        String text = greeting + "\n\n" + a.message + "\n\n" + button + ": " + url + "\nCalibo AI Academy";
        String html = """
                <!doctype html><html lang="en"><body style="background:#edf3f7;padding:18px">
                <div style="max-width:520px;margin:auto;background:white;border-top:5px solid #08786e;padding:26px;color:#142342;font:16px/1.6 Arial,sans-serif">
                <strong style="color:#08786e">Calibo AI Academy</strong>
                <h1 style="font-size:24px">%s</h1><p>%s</p><p>%s</p>
                <a style="display:inline-block;background:#08786e;padding:12px 20px;border-radius:6px;color:white;text-decoration:none" href="%s">%s</a>
                <p style="font-size:13px;color:#526078">Sign in to check your latest records.</p></div></body></html>
                """.formatted(title, HtmlUtils.htmlEscape(greeting), HtmlUtils.htmlEscape(a.message).replace("\n", "<br>"),
                        HtmlUtils.htmlEscape(url), button);
        mail.sendMessage(a.email, "Calibo | " + title, text, html);
    }
}
