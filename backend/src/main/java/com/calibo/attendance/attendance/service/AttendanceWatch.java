package com.calibo.attendance.attendance.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.notification.service.NotificationService;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.calibo.attendance.auth.service.AlertMail;
import java.time.*;
import java.util.*;

@Service
public class AttendanceWatch {
    private final JdbcTemplate db;
    private final EntityManager em;
    private final AttendanceSummaryService summaries;
    private final AuthorizationService auth;
    private final SystemSettingsReader settings;
    private final NotificationService notifications;
    private final Clock clock;
    private final AlertMail alerts;

    public AttendanceWatch(JdbcTemplate db, EntityManager em, AttendanceSummaryService summaries,
            AuthorizationService auth, SystemSettingsReader settings, NotificationService notifications,
            Clock clock, AlertMail alerts) {
        this.alerts = alerts;
        this.db = db;
        this.em = em;
        this.summaries = summaries;
        this.auth = auth;
        this.settings = settings;
        this.notifications = notifications;
        this.clock = clock;
    }

    private record Member(long id, long userId, String name, String code, long batchId, String batch) {}
    public record Warning(String name, String code, String batch, AttendanceRisk risk) {}
    private record Roster(List<Member> members, Map<Long, AttendanceSummaryService.Snapshot> totals) {}

    private Roster roster(LocalDate day) {
        var members = db.query("""
                select l.id, u.id, u.full_name, l.learner_code, b.id, b.batch_code
                from learner_batches a join learners l on a.learner_id=l.id
                join users u on u.id=l.user_id join batches b on a.batch_id=b.id
                where u.is_active and b.status='ACTIVE' and ? between b.start_date and b.end_date
                and a.assigned_from <= ? and (a.assigned_to is null or a.assigned_to >= ?)
                and l.enrollment_date <= ? order by b.batch_code, l.learner_code
                """, (rs, i) -> new Member(rs.getLong(1), rs.getLong(2), rs.getString(3),
                        rs.getString(4), rs.getLong(5), rs.getString(6)), day, day, day, day);
        return new Roster(members, summaries.monthSnapshots(em,
                members.stream().map(Member::id).distinct().toList(), day));
    }

    @Transactional(readOnly = true)
    public List<Warning> warnings() {
        auth.requireAdmin();
        auth.requirePermission(Permission.ATTENDANCE_READ_ALL);
        var roster = roster(settings.today());
        List<Warning> result = new ArrayList<>();
        int target = settings.getWarningTarget();
        boolean countAbsence = settings.getAttendanceCalculationPolicy().countAbsence();
        for (var m : roster.members()) {
            var snapshot = roster.totals().get(m.id());
            if (snapshot == null) continue;
            var risk = AttendanceRisk.of(snapshot.summary(), target, countAbsence);
            if (risk != null) result.add(new Warning(m.name(), m.code(), m.batch(), risk));
        }
        result.sort(Comparator.comparing(w -> w.risk().rate()));
        return result;
    }

    @Transactional(readOnly = true)
    public List<String> mine() {
        var day = settings.today();
        var risk = AttendanceRisk.of(summaries.getOwnSummary(day.withDayOfMonth(1), day), settings.getWarningTarget(),
                settings.getAttendanceCalculationPolicy().countAbsence());
        return risk == null ? List.of() : List.of(risk.message());
    }

    @Transactional
    public void remind() {
        var now = ZonedDateTime.now(clock.withZone(settings.getTimezone()));
        if (now.getHour() < 16 || !settings.isNotificationsEnabled()) return;
        if (!Boolean.TRUE.equals(db.queryForObject(
                "select pg_try_advisory_xact_lock(211265, 12104)", Boolean.class))) return;
        LocalDate day = now.toLocalDate();
        String learnerTitle = "Attendance check · " + day;
        String trainerTitle = "Mark attendance · " + day;
        var sent = new HashSet<>(db.queryForList(
                "select user_id from notifications where title in (?, ?)", Long.class,
                learnerTitle, trainerTitle));
        var roster = roster(day);
        if (now.getHour() >= 17 && alerts.dailyEnabled()) {
            Map<Long, Map<String, String>> statuses = new LinkedHashMap<>();
            Map<Long, Member> recipients = new HashMap<>();
            for (var member : roster.members()) {
                var snapshot = roster.totals().get(member.id());
                if (snapshot == null) continue;
                var mark = snapshot.today().get(member.batchId());
                if (mark == null) continue;
                statuses.computeIfAbsent(member.userId(), id -> new TreeMap<>())
                        .put(member.batch(), DailyAttendanceEmail.status(mark));
                recipients.put(member.userId(), member);
            }
            statuses.forEach((user, batches) -> {
                var summary = roster.totals().get(recipients.get(user).id()).summary();
                alerts.daily(user, day, DailyAttendanceEmail.message(day, batches, summary));
            });
        }
        Set<Long> pending = new HashSet<>();
        int target = settings.getWarningTarget();
        boolean countAbsence = settings.getAttendanceCalculationPolicy().countAbsence();
        for (var m : roster.members()) {
            var snapshot = roster.totals().get(m.id());
            if (snapshot == null) continue;
            if (snapshot.pendingBatches().contains(m.batchId())) pending.add(m.batchId());
            var risk = AttendanceRisk.of(snapshot.summary(), target, countAbsence);
            if (risk != null && sent.add(m.userId())) {
                notifications.sendNotification(m.userId(), learnerTitle, risk.message(),
                        NotificationType.ATTENDANCE);
                alerts.learner(m.userId(), day, risk);
            }
        }
        if (pending.isEmpty()) return;
        Map<Long, Set<String>> tasks = new HashMap<>();
        db.query("""
                select t.user_id, b.id, b.batch_code from trainer_batches a
                join trainers t on t.id=a.trainer_id join batches b on b.id=a.batch_id
                join users u on u.id=t.user_id where u.is_active and a.assigned_from <= ?
                and (a.assigned_to is null or a.assigned_to >= ?)
                """, (org.springframework.jdbc.core.RowCallbackHandler) rs -> {
            if (pending.contains(rs.getLong(2))) {
                tasks.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getString(3));
            }
        }, day, day);
        tasks.forEach((user, batches) -> {
            if (!sent.add(user)) return;
            alerts.trainer(user, day, batches);
            notifications.sendNotification(user, trainerTitle,
                    "Please mark outstanding attendance for " + String.join(", ", batches) + ".",
                    NotificationType.ATTENDANCE);
        });
    }
}
