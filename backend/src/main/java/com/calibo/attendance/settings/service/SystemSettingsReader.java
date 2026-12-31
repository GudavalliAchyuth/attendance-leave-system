
package com.calibo.attendance.settings.service;

import com.calibo.attendance.settings.entity.SystemSetting;
import com.calibo.attendance.attendance.service.AttendanceCalculationPolicy;
import com.calibo.attendance.settings.repository.SystemSettingRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SystemSettingsReader {

    private final SystemSettingRepository repository;
    private final Clock clock;

    public SystemSettingsReader(
            SystemSettingRepository repository,
            Clock clock) {

        this.repository = repository;
        this.clock = clock;
    }

    public static final String TIMEZONE =
            "application.timezone";

    public static final String ATTENDANCE_CALCULATION_POLICY = "attendance.calculation_policy";

    public AttendanceCalculationPolicy getAttendanceCalculationPolicy() {
        try {
            return AttendanceCalculationPolicy.fromValue(getRequiredValue(ATTENDANCE_CALCULATION_POLICY));
        } catch (IllegalArgumentException e) {
            throw invalidSetting(ATTENDANCE_CALCULATION_POLICY);
        }
    }

    public static final String WARNING_TARGET = "attendance.warning_target_percent";

    public int getWarningTarget() {
        int target = getInteger(WARNING_TARGET);
        if (target < 1 || target > 99) throw invalidSetting(WARNING_TARGET);
        return target;
    }

    public static final String CORRECTION_WINDOW =
            "attendance.correction_window_days";

    public static final String MULTIPLE_TRAINERS =
            "batch.allow_multiple_trainers";

    public static final String DEFAULT_WORKING_DAYS =
            "batch.default_working_days";

    public static final String PAST_DATE_LEAVE =
            "leave.allow_past_date_application";

    public static final String TRAINER_APPROVAL =
            "leave.trainer_approval_enabled";

    public static final String NOTIFICATIONS_ENABLED =
            "notifications.enabled";

    public ZoneId getTimezone() {

        Object value = getRequiredValue(TIMEZONE);

        if (!(value instanceof String timezone)) {
            throw invalidSetting(TIMEZONE);
        }

        return ZoneId.of(timezone);
    }

    public LocalDate today() {

        return LocalDate.now(
                clock.withZone(getTimezone()));
    }

    public int getCorrectionWindowDays() {

        int days = getInteger(CORRECTION_WINDOW);

        if (days < 0 || days > 365) {
            throw invalidSetting(CORRECTION_WINDOW);
        }

        return days;
    }

    public boolean isMultipleTrainersAllowed() {

        return getBoolean(MULTIPLE_TRAINERS);
    }

    @Transactional
    public boolean lockMultipleTrainerPolicy() {

        Object value = repository
                .findByKeyForUpdate(MULTIPLE_TRAINERS)
                .map(SystemSetting::getSettingValue)
                .orElseThrow(() ->
                        invalidSetting(MULTIPLE_TRAINERS));

        if (!(value instanceof Boolean allowed)) {
            throw invalidSetting(MULTIPLE_TRAINERS);
        }

        return allowed;
    }

    public boolean isPastDateLeaveAllowed() {

        return getBoolean(PAST_DATE_LEAVE);
    }

    public boolean isTrainerApprovalEnabled() {

        return getBoolean(TRAINER_APPROVAL);
    }

    public boolean isNotificationsEnabled() {

        return getBoolean(NOTIFICATIONS_ENABLED);
    }

    public List<Integer> getDefaultWorkingDays() {

        Object value =
                getRequiredValue(DEFAULT_WORKING_DAYS);

        if (!(value instanceof List<?> days)
                || days.isEmpty()
                || days.size() > 7) {

            throw invalidSetting(DEFAULT_WORKING_DAYS);
        }

        List<Integer> workingDays = days.stream()
                .map(day -> toInteger(
                        day, DEFAULT_WORKING_DAYS))
                .sorted()
                .toList();

        if (workingDays.stream().anyMatch(
                day -> day < 1 || day > 7)
                || workingDays.stream().distinct().count()
                        != workingDays.size()) {

            throw invalidSetting(DEFAULT_WORKING_DAYS);
        }

        return workingDays;
    }

    private Object getRequiredValue(String key) {

        return repository.findById(key)
                .map(SystemSetting::getSettingValue)
                .orElseThrow(() -> invalidSetting(key));
    }

    private boolean getBoolean(String key) {

        Object value = getRequiredValue(key);

        if (!(value instanceof Boolean result)) {
            throw invalidSetting(key);
        }

        return result;
    }

    private int getInteger(String key) {

        return toInteger(getRequiredValue(key), key);
    }

    private int toInteger(Object value, String key) {

        if (!(value instanceof Number number)) {
            throw invalidSetting(key);
        }

        try {
            return new BigDecimal(number.toString())
                    .intValueExact();

        } catch (ArithmeticException
                 | NumberFormatException exception) {

            throw invalidSetting(key);
        }
    }

    private IllegalStateException invalidSetting(
            String key) {

        return new IllegalStateException(
                "Missing or invalid system setting: " + key);
    }
}
