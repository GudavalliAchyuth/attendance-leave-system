package com.calibo.attendance.common.validation.annotation;

import com.calibo.attendance.common.validation.validator.WorkingDaysValidator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = WorkingDaysValidator.class)
@Target({
        ElementType.FIELD,
        ElementType.METHOD,
        ElementType.PARAMETER,
        ElementType.TYPE_USE,
        ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidWorkingDays {

    String message() default
            "Working days must contain 1 to 7 unique "
            + "values between 1 and 7";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}