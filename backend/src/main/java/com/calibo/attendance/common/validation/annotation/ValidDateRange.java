package com.calibo.attendance.common.validation.annotation;

import com.calibo.attendance.common.validation.validator.DateRangeValidator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = DateRangeValidator.class)
@Target({
        ElementType.TYPE,
        ElementType.ANNOTATION_TYPE
})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidDateRange {

    String startField();

    String endField();

    String message() default
            "End date cannot be before start date";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}