package com.calibo.attendance.common.validation.annotation;

import com.calibo.attendance.common.validation.validator.AttendanceStatusValidator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = AttendanceStatusValidator.class)
@Target({
        ElementType.FIELD,
        ElementType.METHOD,
        ElementType.PARAMETER,
        ElementType.TYPE_USE,
        ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
public @interface MarkableAttendanceStatus {

    String message() default
            "Attendance status must be PRESENT, ABSENT or LATE";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}