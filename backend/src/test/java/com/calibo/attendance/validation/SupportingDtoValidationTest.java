package com.calibo.attendance.validation;

import com.calibo.attendance.holiday.dto.*;
import com.calibo.attendance.settings.dto.*;
import com.calibo.attendance.report.dto.*;
import com.calibo.attendance.audit.dto.*;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SupportingDtoValidationTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    private static final LocalDate START =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END =
            LocalDate.of(2026, 12, 31);

    @BeforeAll
    static void setup() {

        factory = Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    @AfterAll
    static void cleanup() {

        factory.close();
    }

    private void assertValid(Object request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(Object request) {

        assertFalse(
                validator.validate(request).isEmpty()
        );
    }

    private UpdateApplicationSettingsRequest settings(
            String timezone,
            Integer correctionDays,
            List<Integer> workingDays
    ) {

        return new UpdateApplicationSettingsRequest(
                timezone,
                correctionDays,
                true,
                workingDays,
                false,
                false,
                true
        );
    }

    private ReportFilterRequest filters(
            LocalDate from,
            LocalDate to,
            Long batchId,
            Long learnerId
    ) {

        return new ReportFilterRequest(
                from,
                to,
                batchId,
                learnerId,
                null,
                null
        );
    }

    @Test
    void acceptsGlobalHoliday() {

        assertValid(new CreateHolidayRequest(
                "Holiday",
                START,
                null,
                "Global holiday"
        ));
    }

    @Test
    void acceptsBatchHoliday() {

        assertValid(new CreateHolidayRequest(
                "Batch Holiday",
                START,
                1L,
                null
        ));
    }

    @Test
    void rejectsBlankHolidayName() {

        assertInvalid(new CreateHolidayRequest(
                "", START, null, null
        ));
    }

    @Test
    void rejectsMissingHolidayDate() {

        assertInvalid(new CreateHolidayRequest(
                "Holiday", null, null, null
        ));
    }

    @Test
    void rejectsInvalidHolidayBatchId() {

        assertInvalid(new CreateHolidayRequest(
                "Holiday", START, 0L, null
        ));
    }

    @Test
    void rejectsOversizedHolidayDescription() {

        assertInvalid(new CreateHolidayRequest(
                "Holiday",
                START,
                null,
                "a".repeat(1001)
        ));
    }

    @Test
    void acceptsHolidayUpdate() {

        assertValid(new UpdateHolidayRequest(
                "Updated Holiday",
                END,
                null,
                null
        ));
    }

    @Test
    void acceptsValidApplicationSettings() {

        assertValid(settings(
                "Asia/Kolkata",
                3,
                List.of(1, 2, 3, 4, 5)
        ));
    }

    @Test
    void rejectsInvalidTimezone() {

        assertInvalid(settings(
                "Invalid/Timezone",
                3,
                List.of(1)
        ));
    }

    @Test
    void rejectsNegativeCorrectionWindow() {

        assertInvalid(settings(
                "Asia/Kolkata",
                -1,
                List.of(1)
        ));
    }

    @Test
    void acceptsZeroCorrectionWindow() {

        assertValid(settings(
                "Asia/Kolkata",
                0,
                List.of(1)
        ));
    }

    @Test
    void rejectsOversizedCorrectionWindow() {

        assertInvalid(settings(
                "Asia/Kolkata",
                366,
                List.of(1)
        ));
    }

    @Test
    void rejectsDuplicateDefaultWorkingDays() {

        assertInvalid(settings(
                "Asia/Kolkata",
                3,
                List.of(1, 1)
        ));
    }

    @Test
    void rejectsMissingDefaultWorkingDays() {

        assertInvalid(settings(
                "Asia/Kolkata",
                3,
                null
        ));
    }

    @Test
    void rejectsMissingSettingValue() {

        assertInvalid(
                new UpdateSystemSettingRequest(null)
        );
    }

    @Test
    void acceptsBooleanSettingValue() {

        assertValid(
                new UpdateSystemSettingRequest(false)
        );
    }

    @Test
    void acceptsValidReportFilters() {

        assertValid(filters(
                START, END, null, null
        ));
    }

    @Test
    void rejectsReversedReportDates() {

        assertInvalid(filters(
                END, START, null, null
        ));
    }

    @Test
    void acceptsMaximumReportPeriod() {

        assertValid(filters(
                START,
                START.plusDays(365),
                null,
                null
        ));
    }

    @Test
    void rejectsOversizedReportPeriod() {

        assertInvalid(filters(
                START,
                START.plusDays(366),
                null,
                null
        ));
    }

    @Test
    void rejectsInvalidReportBatchId() {

        assertInvalid(filters(
                START, END, 0L, null
        ));
    }

    @Test
    void acceptsDailyExport() {

        assertValid(new ReportExportRequest(
                ReportType.DAILY,
                ReportExportFormat.CSV,
                filters(START, START, null, null)
        ));
    }

    @Test
    void rejectsMultiDateDailyExport() {

        assertInvalid(new ReportExportRequest(
                ReportType.DAILY,
                ReportExportFormat.CSV,
                filters(START, END, null, null)
        ));
    }

    @Test
    void acceptsMonthlyExport() {

        assertValid(new ReportExportRequest(
                ReportType.MONTHLY,
                ReportExportFormat.EXCEL,
                filters(START, END, null, null)
        ));
    }

    @Test
    void rejectsIncompleteMonthlyExport() {

        assertInvalid(new ReportExportRequest(
                ReportType.MONTHLY,
                ReportExportFormat.EXCEL,
                filters(
                        START.plusDays(1),
                        END,
                        null,
                        null
                )
        ));
    }

    @Test
    void rejectsIndividualExportWithoutLearner() {

        assertInvalid(new ReportExportRequest(
                ReportType.INDIVIDUAL,
                ReportExportFormat.CSV,
                filters(START, END, null, null)
        ));
    }

    @Test
    void acceptsIndividualExportWithLearner() {

        assertValid(new ReportExportRequest(
                ReportType.INDIVIDUAL,
                ReportExportFormat.CSV,
                filters(START, END, null, 1L)
        ));
    }

    @Test
    void rejectsBatchExportWithoutBatch() {

        assertInvalid(new ReportExportRequest(
                ReportType.BATCH,
                ReportExportFormat.EXCEL,
                filters(START, END, null, null)
        ));
    }

    @Test
    void acceptsBatchExportWithBatch() {

        assertValid(new ReportExportRequest(
                ReportType.BATCH,
                ReportExportFormat.EXCEL,
                filters(START, END, 1L, null)
        ));
    }

    @Test
    void validatesNestedReportFilters() {

        assertInvalid(new ReportExportRequest(
                ReportType.BATCH,
                ReportExportFormat.EXCEL,
                filters(START, END, -1L, null)
        ));
    }

    @Test
    void acceptsAuditFiltersWithoutTimeRange() {

        assertValid(new AttendanceAuditFilterRequest(
                1L, null, null, null, null, null
        ));
    }

    @Test
    void acceptsValidAuditTimeRange() {

        assertValid(new AttendanceAuditFilterRequest(
                null,
                null,
                1L,
                null,
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2027-01-01T00:00:00Z")
        ));
    }

    @Test
    void rejectsIncompleteAuditTimeRange() {

        assertInvalid(new AttendanceAuditFilterRequest(
                null,
                null,
                null,
                null,
                Instant.parse("2026-12-01T00:00:00Z"),
                null
        ));
    }

    @Test
    void rejectsEqualAuditTimestamps() {

        Instant time =
                Instant.parse("2026-12-01T00:00:00Z");

        assertInvalid(new AttendanceAuditFilterRequest(
                null,
                null,
                null,
                null,
                time,
                time
        ));
    }

    @Test
    void rejectsReversedAuditTimestamps() {

        assertInvalid(new AttendanceAuditFilterRequest(
                null,
                null,
                null,
                null,
                Instant.parse("2027-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")
        ));
    }
}