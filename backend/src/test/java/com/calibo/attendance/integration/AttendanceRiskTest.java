package com.calibo.attendance.integration;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceRisk;
import com.calibo.attendance.attendance.service.AttendanceCalculationService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AttendanceRiskTest {
    private AttendanceRisk risk(String present, String resolved) {
        var a = new BigDecimal(present);
        var n = new BigDecimal(resolved);
        return AttendanceRisk.of(new AttendanceSummaryResponse(null, null, 0, 0, 0, 0, 0,
                0, 1, 0, 0, BigDecimal.ZERO, n, a, n.subtract(a), BigDecimal.ONE,
                new AttendanceCalculationService().calculatePercentage(a, n), false));
    }

    @Test void noMarksOrStillSafeAtExactly75() {
        assertNull(risk("0", "0"));
        assertNull(risk("3", "3"));
        assertNull(risk("9", "11"));
    }

    @Test void exactThresholdAndRecovery() {
        assertEquals("AT_RISK", risk("3","4").level());
        assertEquals(new BigDecimal("60.00"), risk("3","4").afterAbsence());
        assertEquals("LOW", risk("2","4").level());
        assertEquals(4, risk("2","4").recoveryDays());
        assertEquals(2, risk("1.5","2.5").recoveryDays());
        assertTrue(risk("1","2").provisional());
    }
}
