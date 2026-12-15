package com.calibo.attendance.common.validation.validator;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.annotation.MarkableAttendanceStatus;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AttendanceStatusValidator
        implements ConstraintValidator<
                MarkableAttendanceStatus,
                AttendanceStatus
        > {

    @Override
    public boolean isValid(
            AttendanceStatus status,
            ConstraintValidatorContext context
    ) {

        if (status == null) {
            return true;
        }

        return switch (status) {

            case PRESENT, ABSENT, LATE -> true;

            case ON_LEAVE, PENDING -> false;
        };
    }
}