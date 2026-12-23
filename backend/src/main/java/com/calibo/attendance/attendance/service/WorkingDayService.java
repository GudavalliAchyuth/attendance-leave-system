
package com.calibo.attendance.attendance.service;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.BusinessRuleException;
import com.calibo.attendance.holiday.repository.HolidayRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class WorkingDayService {

    private final HolidayRepository holidayRepository;

    public WorkingDayService(
            HolidayRepository holidayRepository) {

        this.holidayRepository = holidayRepository;
    }

    public boolean isWithinBatchPeriod(
            Batch batch,
            LocalDate date) {

        return !date.isBefore(batch.getStartDate())
                && !date.isAfter(batch.getEndDate());
    }

    public boolean isScheduledWorkingDay(
            Batch batch,
            LocalDate date) {

        short day = (short) date.getDayOfWeek().getValue();

        return Arrays.asList(batch.getWorkingDays())
                .contains(day);
    }

    public boolean isHoliday(
            Batch batch,
            LocalDate date) {

        return holidayRepository
                .countApplicableHolidaysOnDate(
                        batch.getId(), date) > 0;
    }

    public Set<LocalDate> getHolidayDates(Batch batch, LocalDate fromDate, LocalDate toDate) {
        return Set.copyOf(holidayRepository.findApplicableHolidayDates(
                batch.getId(), fromDate, toDate));
    }

    public boolean isWorkingDay(
            Batch batch,
            LocalDate date) {

        return isWithinBatchPeriod(batch, date)
                && isScheduledWorkingDay(batch, date)
                && !isHoliday(batch, date);
    }

    public void requireWorkingDay(
            Batch batch,
            LocalDate date) {

        if (date == null) {
            throw new BadRequestException(
                    "Attendance date is required");
        }

        if (!isWithinBatchPeriod(batch, date)) {

            throw new BusinessRuleException(
                    "Date is outside the batch period");
        }

        if (!isScheduledWorkingDay(batch, date)) {

            throw new BusinessRuleException(
                    "Selected date is not a scheduled working day");
        }

        if (isHoliday(batch, date)) {

            throw new BusinessRuleException(
                    "Selected date is a holiday");
        }
    }

    public List<LocalDate> getWorkingDates(
            Batch batch,
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null
                || toDate == null
                || toDate.isBefore(fromDate)) {

            throw new BadRequestException(
                    "Invalid date range");
        }

        LocalDate start = fromDate.isBefore(
                batch.getStartDate())
                ? batch.getStartDate()
                : fromDate;

        LocalDate end = toDate.isAfter(
                batch.getEndDate())
                ? batch.getEndDate()
                : toDate;

        if (end.isBefore(start)) {
            return List.of();
        }

        Set<LocalDate> holidays = new HashSet<>(
                holidayRepository.findApplicableHolidayDates(
                        batch.getId(), start, end));

        return start.datesUntil(end.plusDays(1))
                .filter(date ->
                        isScheduledWorkingDay(batch, date))
                .filter(date -> !holidays.contains(date))
                .toList();
    }

    public long countWorkingDays(
            Batch batch,
            LocalDate fromDate,
            LocalDate toDate) {

        return getWorkingDates(
                batch, fromDate, toDate).size();
    }
}
