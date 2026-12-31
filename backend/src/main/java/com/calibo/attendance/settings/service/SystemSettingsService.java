
package com.calibo.attendance.settings.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.attendance.service.AttendanceCalculationPolicy;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.settings.dto.*;
import com.calibo.attendance.settings.entity.SystemSetting;
import com.calibo.attendance.settings.mapper.SystemSettingMapper;
import com.calibo.attendance.settings.repository.SystemSettingRepository;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.*;

import static com.calibo.attendance.settings.service.SystemSettingsReader.*;

@Service
@Transactional(readOnly = true)
public class SystemSettingsService {

    private final SystemSettingRepository repository;
    private final SystemSettingsReader reader;
    private final SystemSettingMapper mapper;
    private final AuthorizationService authorizationService;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    public SystemSettingsService(
            SystemSettingRepository repository,
            SystemSettingsReader reader,
            SystemSettingMapper mapper,
            AuthorizationService authorizationService,
            UserRepository userRepository,
            EntityManager entityManager) {

        this.repository = repository;
        this.reader = reader;
        this.mapper = mapper;
        this.authorizationService = authorizationService;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    public List<SystemSettingResponse> getAllSettings() {

        requireRead();

        return repository.findAllByOrderBySettingKeyAsc()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    public SystemSettingResponse getSetting(String key) {

        requireRead();

        return mapper.toResponse(
                repository.findById(key)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Setting not found: " + key)));
    }

    public ApplicationSettingsResponse getApplicationSettings() {

        requireRead();

        return buildApplicationSettings();
    }

    @Transactional
    public SystemSettingResponse updateSetting(
            String key,
            UpdateSystemSettingRequest request) {

        requireUpdate();

        Object value = validateValue(
                key, request.settingValue());

        SystemSetting setting = lockSetting(key);

        validatePolicyChange(key, value);

        setting.updateValue(value, currentUser());

        return mapper.toResponse(
                repository.saveAndFlush(setting));
    }

    @Transactional
    public ApplicationSettingsResponse updateApplicationSettings(
            UpdateApplicationSettingsRequest request) {

        requireUpdate();

        Map<String, Object> values = new LinkedHashMap<>();

        values.put(TIMEZONE, request.timezone());
        if (request.attendanceWarningTarget() != null) {
            values.put(WARNING_TARGET, request.attendanceWarningTarget());
        }

        if (request.attendanceCalculationPolicy() != null) {
            values.put(ATTENDANCE_CALCULATION_POLICY, request.attendanceCalculationPolicy());
        }

        values.put(
                CORRECTION_WINDOW,
                request.attendanceCorrectionWindowDays());

        values.put(
                MULTIPLE_TRAINERS,
                request.allowMultipleTrainers());

        values.put(
                DEFAULT_WORKING_DAYS,
                request.defaultWorkingDays());

        values.put(
                PAST_DATE_LEAVE,
                request.allowPastDateLeaveApplication());

        values.put(
                TRAINER_APPROVAL,
                request.trainerApprovalEnabled());

        values.put(
                NOTIFICATIONS_ENABLED,
                request.notificationsEnabled());

        Map<String, Object> validated = new TreeMap<>();

        values.forEach((key, value) ->
                validated.put(key, validateValue(key, value)));

        Map<String, SystemSetting> locked = new LinkedHashMap<>();

        validated.keySet().forEach(key ->
                locked.put(key, lockSetting(key)));

        User user = currentUser();

        validated.forEach((key, value) -> {

            validatePolicyChange(key, value);

            locked.get(key).updateValue(value, user);
        });

        repository.saveAll(locked.values());
        repository.flush();

        return buildApplicationSettings();
    }

    private ApplicationSettingsResponse buildApplicationSettings() {

        return mapper.toApplicationSettings(
                reader.getTimezone().getId(),
                reader.getCorrectionWindowDays(),
                reader.isMultipleTrainersAllowed(),
                reader.getDefaultWorkingDays(),
                reader.isPastDateLeaveAllowed(),
                reader.isTrainerApprovalEnabled(),
                reader.isNotificationsEnabled(), reader.getWarningTarget(),
                reader.getAttendanceCalculationPolicy());
    }

    private Object validateValue(String key, Object value) {

        if (value == null) {

            throw new BadRequestException(
                    "Setting value is required");
        }

        return switch (key) {

            case TIMEZONE -> validateTimezone(value);

            case WARNING_TARGET -> validateInteger(value, 1, 99);

            case ATTENDANCE_CALCULATION_POLICY -> validateCalculationPolicy(value);

            case CORRECTION_WINDOW ->
                    validateInteger(value, 0, 365);

            case DEFAULT_WORKING_DAYS ->
                    validateWorkingDays(value);

            case MULTIPLE_TRAINERS,
                 PAST_DATE_LEAVE,
                 TRAINER_APPROVAL,
                 NOTIFICATIONS_ENABLED ->
                    validateBoolean(value);

            default -> throw new BadRequestException(
                    "Unsupported setting: " + key);
        };
    }

    private Object validateCalculationPolicy(Object value) {
        try {
            return AttendanceCalculationPolicy.fromValue(value).toValue();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    private String validateTimezone(Object value) {

        if (!(value instanceof String timezone)
                || timezone.isBlank()
                || timezone.length() > 100) {

            throw new BadRequestException(
                    "Invalid application timezone");
        }

        try {

            return ZoneId.of(timezone.strip()).getId();

        } catch (Exception exception) {

            throw new BadRequestException(
                    "Invalid application timezone");
        }
    }

    private int validateInteger(
            Object value,
            int minimum,
            int maximum) {

        if (!(value instanceof Number number)) {

            throw new BadRequestException(
                    "An integer value is required");
        }

        int result;

        try {

            result = new java.math.BigDecimal(
                    number.toString()).intValueExact();

        } catch (ArithmeticException | NumberFormatException exception) {

            throw new BadRequestException(
                    "An integer value is required");
        }

        if (result < minimum || result > maximum) {

            throw new BadRequestException(
                    "Value must be between "
                    + minimum + " and " + maximum);
        }

        return result;
    }

    private boolean validateBoolean(Object value) {

        if (!(value instanceof Boolean result)) {

            throw new BadRequestException(
                    "A boolean value is required");
        }

        return result;
    }

    private List<Integer> validateWorkingDays(Object value) {

        if (!(value instanceof List<?> days)
                || days.isEmpty()
                || days.size() > 7) {

            throw new BadRequestException(
                    "Select between one and seven working days");
        }

        Set<Integer> uniqueDays = new TreeSet<>();

        for (Object day : days) {

            int validatedDay = validateInteger(day, 1, 7);

            if (!uniqueDays.add(validatedDay)) {

                throw new BadRequestException(
                        "Duplicate working days are not allowed");
            }
        }

        return List.copyOf(uniqueDays);
    }

    private void validatePolicyChange(
            String key,
            Object value) {

        if (MULTIPLE_TRAINERS.equals(key)
                && Boolean.FALSE.equals(value)) {

            Number conflicts = (Number) entityManager
                    .createNativeQuery("""
                        SELECT COUNT(*)
                        FROM trainer_batches a
                        JOIN trainer_batches b
                          ON a.batch_id = b.batch_id
                         AND a.id < b.id
                         AND a.trainer_id <> b.trainer_id
                         AND a.assigned_from <=
                             COALESCE(b.assigned_to, 'infinity'::date)
                         AND b.assigned_from <=
                             COALESCE(a.assigned_to, 'infinity'::date)
                        WHERE COALESCE(a.assigned_to, 'infinity'::date)
                              >= :today
                          AND COALESCE(b.assigned_to, 'infinity'::date)
                              >= :today
                        """)
                    .setParameter("today", reader.today())
                    .getSingleResult();

            if (conflicts.longValue() > 0) {

                throw new ConflictException(
                        "Resolve overlapping trainer assignments "
                        + "before disabling multiple trainers");
            }
        }
    }

    private SystemSetting lockSetting(String key) {

        return repository.findByKeyForUpdate(key)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Setting not found: " + key));
    }

    private User currentUser() {

        return userRepository.findById(
                        authorizationService
                                .getCurrentUser().userId())
                .filter(User::isActive)
                .orElseThrow(UnauthorizedException::new);
    }

    private void requireRead() {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.SYSTEM_SETTING_READ);
    }

    private void requireUpdate() {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.SYSTEM_SETTING_UPDATE);
    }
}
