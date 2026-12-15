package com.calibo.attendance.holiday.mapper;

import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.holiday.dto.HolidayResponse;
import com.calibo.attendance.holiday.entity.Holiday;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class HolidayMapper {

    private final BatchMapper batchMapper;

    public HolidayMapper(BatchMapper batchMapper) {

        this.batchMapper = batchMapper;
    }

    public HolidayResponse toResponse(
            Holiday holiday
    ) {

        Objects.requireNonNull(
                holiday,
                "Holiday is required"
        );

        return new HolidayResponse(
                holiday.getId(),
                holiday.getHolidayName(),
                holiday.getHolidayDate(),
                holiday.isGlobalHoliday(),

                holiday.getBatch() == null
                        ? null
                        : batchMapper.toSummary(
                                holiday.getBatch()
                        ),

                holiday.getDescription(),
                holiday.getCreatedBy().getId(),
                holiday.getCreatedBy().getFullName(),
                holiday.getCreatedAt()
        );
    }
}