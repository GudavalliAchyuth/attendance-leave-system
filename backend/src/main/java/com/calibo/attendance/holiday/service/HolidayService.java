
package com.calibo.attendance.holiday.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.holiday.dto.*;
import com.calibo.attendance.holiday.entity.Holiday;
import com.calibo.attendance.holiday.mapper.HolidayMapper;
import com.calibo.attendance.holiday.repository.HolidayRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class HolidayService {

    private final HolidayRepository holidayRepository;
    private final BatchRepository batchRepository;
    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final HolidayMapper holidayMapper;
    private final BatchMapper batchMapper;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public HolidayService(
            HolidayRepository holidayRepository,
            BatchRepository batchRepository,
            UserRepository userRepository,
            AttendanceRepository attendanceRepository,
            HolidayMapper holidayMapper,
            BatchMapper batchMapper,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.holidayRepository = holidayRepository;
        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
        this.attendanceRepository = attendanceRepository;
        this.holidayMapper = holidayMapper;
        this.batchMapper = batchMapper;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;
        this.settingsReader = settingsReader;
    }

    @Transactional
    public HolidayResponse createHoliday(
            CreateHolidayRequest request) {

        authorizationService.requireAdmin();
        authorizationService.requirePermission(
                Permission.HOLIDAY_CREATE);

        Batch batch = resolveBatch(request.batchId());

        validateHolidayDate(request.holidayDate(), batch);

        ensureUnique(
                request.holidayDate(),
                request.batchId(),
                null);

        ensureNoAttendance(
                request.holidayDate(),
                request.batchId());

        Holiday holiday = new Holiday(
                request.holidayName().strip(),
                request.holidayDate(),
                batch,
                normalize(request.description()),
                currentUser());

        return holidayMapper.toResponse(
                holidayRepository.saveAndFlush(holiday));
    }

    public Page<HolidayResponse> getHolidays(
            Long batchId,
            Boolean globalOnly,
            int page,
            int size) {

        authorizationService.requireAdmin();
        authorizationService.requirePermission(
                Permission.HOLIDAY_READ);

        validatePagination(page, size);

        if (Boolean.TRUE.equals(globalOnly)
                && batchId != null) {

            throw new BadRequestException(
                    "Select either global holidays or a batch");
        }

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("holidayDate"),
                        Sort.Order.asc("id")));

        Page<Holiday> holidays;

        if (Boolean.TRUE.equals(globalOnly)) {

            holidays = holidayRepository
                    .findByBatchIsNull(pageable);

        } else if (batchId != null) {

            requireBatch(batchId);

            holidays = holidayRepository
                    .findByBatch_Id(batchId, pageable);

        } else {

            holidays = holidayRepository.findAll(pageable);
        }

        return holidays.map(holidayMapper::toResponse);
    }

    public HolidayResponse getHoliday(Long holidayId) {

        authorizationService.requirePermission(
                Permission.HOLIDAY_READ);

        Holiday holiday = requireHoliday(holidayId);

        if (!holiday.isGlobalHoliday()) {

            resourceAuthorizationService
                    .requireBatchReadAccess(
                            holiday.getBatch().getId(),
                            settingsReader.today());
        }

        return holidayMapper.toResponse(holiday);
    }

    public HolidayCalendarResponse getCalendar(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate) {

        authorizationService.requirePermission(
                Permission.HOLIDAY_READ);

        validateDateRange(fromDate, toDate);

        Batch batch = null;

        if (batchId != null) {

            batch = requireBatch(batchId);

            resourceAuthorizationService
                    .requireBatchReadAccess(
                            batchId,
                            settingsReader.today());
        }

        List<Holiday> holidays =
                holidayRepository.findApplicableHolidays(
                        batchId,
                        fromDate,
                        toDate);

        List<LocalDate> dates = holidays.stream()
                .map(Holiday::getHolidayDate)
                .distinct()
                .sorted()
                .toList();

        long globalCount = holidays.stream()
                .filter(Holiday::isGlobalHoliday)
                .count();

        return new HolidayCalendarResponse(
                batch == null
                        ? null
                        : batchMapper.toSummary(batch),
                fromDate,
                toDate,
                holidays.size(),
                globalCount,
                holidays.size() - globalCount,
                dates.size(),
                dates,
                holidays.stream()
                        .map(holidayMapper::toResponse)
                        .toList());
    }

    @Transactional
    public HolidayResponse updateHoliday(
            Long holidayId,
            UpdateHolidayRequest request) {

        authorizationService.requireAdmin();
        authorizationService.requirePermission(
                Permission.HOLIDAY_UPDATE);

        Holiday holiday = requireHoliday(holidayId);

        Batch batch = resolveBatch(request.batchId());

        Long oldBatchId = holiday.isGlobalHoliday()
                ? null
                : holiday.getBatch().getId();

        boolean scheduleChanged =
                !holiday.getHolidayDate()
                        .equals(request.holidayDate())
                || !Objects.equals(
                        oldBatchId,
                        request.batchId());

        if (scheduleChanged) {

            validateHolidayDate(
                    holiday.getHolidayDate(),
                    holiday.getBatch());

            validateHolidayDate(
                    request.holidayDate(),
                    batch);

            ensureNoAttendance(
                    holiday.getHolidayDate(),
                    oldBatchId);

            ensureNoAttendance(
                    request.holidayDate(),
                    request.batchId());
        }

        ensureUnique(
                request.holidayDate(),
                request.batchId(),
                holidayId);

        holiday.setHolidayName(
                request.holidayName().strip());

        holiday.setHolidayDate(request.holidayDate());
        holiday.setBatch(batch);
        holiday.setDescription(
                normalize(request.description()));

        return holidayMapper.toResponse(
                holidayRepository.saveAndFlush(holiday));
    }

    @Transactional
    public void deleteHoliday(Long holidayId) {

        authorizationService.requireAdmin();
        authorizationService.requirePermission(
                Permission.HOLIDAY_DELETE);

        Holiday holiday = requireHoliday(holidayId);

        validateHolidayDate(
                holiday.getHolidayDate(),
                holiday.getBatch());

        ensureNoAttendance(
                holiday.getHolidayDate(),
                holiday.isGlobalHoliday()
                        ? null
                        : holiday.getBatch().getId());

        holidayRepository.delete(holiday);
        holidayRepository.flush();
    }

    private Holiday requireHoliday(Long holidayId) {

        return holidayRepository.findById(holidayId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Holiday not found"));
    }

    private Batch requireBatch(Long batchId) {

        return batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    private Batch resolveBatch(Long batchId) {

        if (batchId == null) {
            return null;
        }

        return batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    private void validateHolidayDate(
            LocalDate date,
            Batch batch) {

        if (date == null) {

            throw new BadRequestException(
                    "Holiday date is required");
        }

        if (date.isBefore(settingsReader.today())) {

            throw new BusinessRuleException(
                    "Historical holiday schedules cannot be changed");
        }

        if (batch != null
                && (date.isBefore(batch.getStartDate())
                || (batch.getEndDate() != null
                && date.isAfter(batch.getEndDate())))) {

            throw new BusinessRuleException(
                    "Holiday date must fall within the batch period");
        }
    }

    private void ensureUnique(
            LocalDate date,
            Long batchId,
            Long excludedId) {

        Optional<Holiday> existing = batchId == null
                ? holidayRepository
                        .findByHolidayDateAndBatchIsNull(date)
                : holidayRepository
                        .findByHolidayDateAndBatch_Id(
                                date, batchId);

        if (existing.isPresent()
                && !Objects.equals(
                        existing.get().getId(),
                        excludedId)) {

            throw new DuplicateResourceException(
                    "A holiday already exists for this date and scope");
        }
    }

    private void ensureNoAttendance(
            LocalDate date,
            Long batchId) {

        boolean attendanceExists =
                attendanceRepository.searchAttendance(
                        date,
                        date,
                        batchId,
                        null,
                        null,
                        PageRequest.of(0, 1))
                        .hasContent();

        if (attendanceExists) {

            throw new ConflictException(
                    "Holiday schedule conflicts with existing attendance");
        }
    }

    private void validateDateRange(
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null
                || toDate == null
                || toDate.isBefore(fromDate)
                || ChronoUnit.DAYS.between(
                        fromDate, toDate) > 365) {

            throw new BadRequestException(
                    "A valid date range of up to 366 days is required");
        }
    }

    private void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }

    private User currentUser() {

        return userRepository.findById(
                        authorizationService
                                .getCurrentUser()
                                .userId())
                .filter(User::isActive)
                .orElseThrow(UnauthorizedException::new);
    }

    private String normalize(String value) {

        return value == null || value.isBlank()
                ? null
                : value.strip();
    }
}
