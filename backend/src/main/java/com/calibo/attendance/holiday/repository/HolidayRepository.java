package com.calibo.attendance.holiday.repository;

import com.calibo.attendance.holiday.entity.Holiday;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface HolidayRepository
        extends JpaRepository<Holiday, Long> {

    Optional<Holiday> findByHolidayDateAndBatchIsNull(
            LocalDate holidayDate
    );

    Optional<Holiday> findByHolidayDateAndBatch_Id(
            LocalDate holidayDate,
            Long batchId
    );

    boolean existsByHolidayDateAndBatchIsNull(
            LocalDate holidayDate
    );

    boolean existsByHolidayDateAndBatch_Id(
            LocalDate holidayDate,
            Long batchId
    );

    Page<Holiday> findByBatchIsNull(
            Pageable pageable
    );

    Page<Holiday> findByBatch_Id(
            Long batchId,
            Pageable pageable
    );

    @Query("""
            SELECT h
            FROM Holiday h
            WHERE h.holidayDate BETWEEN :fromDate AND :toDate
              AND (
                    h.batch IS NULL
                    OR h.batch.id = :batchId
              )
            ORDER BY h.holidayDate, h.id
            """)
    List<Holiday> findApplicableHolidays(
            @Param("batchId") Long batchId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT DISTINCT h.holidayDate
            FROM Holiday h
            WHERE h.holidayDate BETWEEN :fromDate AND :toDate
              AND (
                    h.batch IS NULL
                    OR h.batch.id = :batchId
              )
            ORDER BY h.holidayDate
            """)
    List<LocalDate> findApplicableHolidayDates(
            @Param("batchId") Long batchId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT COUNT(h)
            FROM Holiday h
            WHERE h.holidayDate = :date
              AND (
                    h.batch IS NULL
                    OR h.batch.id = :batchId
              )
            """)
    long countApplicableHolidaysOnDate(
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );
}