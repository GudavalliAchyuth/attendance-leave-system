package com.calibo.attendance.auth.service;

import com.calibo.attendance.attendance.service.AttendanceRisk;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AlertMailTest {
    @Autowired EntityManager em;
    @Autowired JdbcTemplate db;
    @Autowired SystemSettingsReader settings;
    private LocalDate day;
    private AlertMail alerts;
    private final OtpMailer mail = mock(OtpMailer.class);
    private final String origin = "https://academy.invalid";
    private final AttendanceRisk low = new AttendanceRisk("LOW", new BigDecimal("70"),
            new BigDecimal("63.64"), 5, false, 80);

    @BeforeEach void setup() {
        day = settings.today();
        when(mail.ready()).thenReturn(true);
        alerts = new AlertMail(db, settings, mail, origin, true);
    }

    private User account(Role role) {
        String name = "qa" + UUID.randomUUID().toString().substring(0,8);
        var u = new User(name, name+"@school.invalid.local", "x".repeat(60), "Test Member", null, role);
        u.approveOtpEmail();
        em.persist(u);
        em.flush();
        return u;
    }

    @Test void workerCannotSeeUncommittedAlert() throws Exception {
        var u = account(Role.TRAINER);
        alerts.trainer(u.getId(), day, Set.of("B1"));
        assertEquals(1, db.queryForObject("select count(*) from alert_email_queue where user_id=?",
                Integer.class, u.getId()).intValue());
        try (var connection = db.getDataSource().getConnection();
             var query = connection.prepareStatement("select count(*) from alert_email_queue where user_id=?")) {
            query.setLong(1, u.getId());
            try (var rows = query.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
        }
    }

    @Test void weeklyLimitAllowsEscalationAndIncludesRecoveryDetails() {
        var u = account(Role.LEARNER);
        String code = "L" + u.getId();
        em.persist(new Learner(u, code, "Demo", day.minusDays(10)));
        em.flush();
        alerts.learner(u.getId(), day.minusDays(1), new AttendanceRisk("AT_RISK",
                new BigDecimal("80"), new BigDecimal("72.73"), 0, false, 80));
        alerts.learner(u.getId(), day, low);
        alerts.learner(u.getId(), day, low);
        alerts.learner(u.getId(), day.plusDays(6), low);
        assertTrue(alerts.deliverOne()); // yesterday is stale
        assertTrue(alerts.deliverOne());
        assertFalse(alerts.deliverOne());
        verify(mail).sendMessage(eq(u.getEmail()), contains("below target"),
                argThat(s -> s.contains(code) && s.contains("70%") && s.contains("80%") && s.contains("5 more")),
                contains(origin + "/learner/attendance"));
        alerts.learner(u.getId(), day.plusDays(7), low);
        assertTrue(alerts.deliverOne());
        verify(mail, times(1)).sendMessage(anyString(),anyString(),anyString(),anyString());
    }

    @Test void dailySummaryIsOptOutIndependentOfRiskAndNeverReplayedTheNextDay() {
        var u = account(Role.LEARNER);
        org.springframework.test.util.ReflectionTestUtils.setField(alerts, "dailyEnabled", true);
        alerts.daily(u.getId(), day.minusDays(1), "Stale");
        alerts.learner(u.getId(), day, low);
        alerts.daily(u.getId(), day, "Present <B1>\nMonth-to-date attendance: 85.00%");
        alerts.daily(u.getId(), day, "Duplicate");
        assertTrue(alerts.deliverOne());
        assertTrue(alerts.deliverOne());
        assertTrue(alerts.deliverOne());
        assertFalse(alerts.deliverOne());
        verify(mail).sendMessage(eq(u.getEmail()), contains("Daily attendance summary"),
                contains("85.00%"), argThat(html -> html.contains("&lt;B1&gt;<br>") &&
                        html.contains(origin + "/learner/attendance")));
        verify(mail, times(2)).sendMessage(anyString(), anyString(), anyString(), anyString());
    }

    @Test void trainerDigestEscapesBatchNamesAndDeduplicates() {
        var u = account(Role.TRAINER);
        for(int i=0;i<2;i++) alerts.trainer(u.getId(), day, Set.of("<B1>", "B2"));
        assertTrue(alerts.deliverOne());
        assertFalse(alerts.deliverOne());
        verify(mail).sendMessage(eq(u.getEmail()), contains("pending"), contains("B2"),
                argThat(h -> h.contains("&lt;B1&gt;") && h.contains(origin + "/trainer/attendance")));
    }

    @Test void approvedAndRejectedDecisionsOnceEach() {
        var u = account(Role.LEARNER);
        var l = new Learner(u, "L" + u.getId(), "Demo", day);
        for (var status : List.of(LeaveStatus.APPROVED, LeaveStatus.REJECTED)) {
            var leave = mock(LeaveApplication.class);
            when(leave.getLearner()).thenReturn(l);
            when(leave.getId()).thenReturn(status == LeaveStatus.APPROVED ? 1L : 2L);
            when(leave.getFromDate()).thenReturn(day);
            when(leave.getToDate()).thenReturn(day.plusDays(1));
            when(leave.getStatus()).thenReturn(status);
            when(leave.isApproved()).thenReturn(status == LeaveStatus.APPROVED);
            alerts.decision(leave, day);
            alerts.decision(leave, day);
            assertTrue(alerts.deliverOne());
            assertFalse(alerts.deliverOne());
            verify(mail).sendMessage(eq(u.getEmail()), contains(status.name().toLowerCase(Locale.ROOT)),
                    contains(day.toString()), contains(origin + "/learner/leaves"));
        }
    }

    @Test void disabledAndChangedAddressNeverSend() {
        var u = account(Role.LEARNER);
        new AlertMail(db,settings,mail,origin,false).learner(u.getId(),day,low);
        assertFalse(alerts.deliverOne());
        alerts.learner(u.getId(),day,low);
        u.setEmail("new"+u.getEmail());
        u.approveOtpEmail();
        em.flush();
        assertTrue(alerts.deliverOne());
        verify(mail,never()).sendMessage(anyString(),anyString(),anyString(),anyString());
    }

    @Test void providerFailureDoesNotReplayOrRetainContent() {
        var u = account(Role.TRAINER);
        doThrow(new IllegalStateException()).when(mail).sendMessage(anyString(),anyString(),anyString(),anyString());
        alerts.trainer(u.getId(),day,Set.of("B1"));
        assertTrue(alerts.deliverOne());
        assertFalse(alerts.deliverOne());
        assertEquals("FAILED", db.queryForObject("""
                select state from alert_email_queue where user_id=? and message is null
                and recipient_digest is null
                """,String.class,u.getId()));
    }
}
