package com.calibo.attendance.common.validation.validator;

import com.calibo.attendance.common.validation.annotation.ValidDateRange;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ValidationException;

import java.lang.reflect.Method;
import java.time.LocalDate;

public class DateRangeValidator
        implements ConstraintValidator<ValidDateRange, Object> {

    private String startField;

    private String endField;

    @Override
    public void initialize(ValidDateRange annotation) {

        this.startField = annotation.startField();

        this.endField = annotation.endField();
    }

    @Override
    public boolean isValid(
            Object value,
            ConstraintValidatorContext context
    ) {

        if (value == null) {
            return true;
        }

        LocalDate startDate = readDate(
                value,
                startField
        );

        LocalDate endDate = readDate(
                value,
                endField
        );

        if (startDate == null || endDate == null) {
            return true;
        }

        if (!endDate.isBefore(startDate)) {
            return true;
        }

        context.disableDefaultConstraintViolation();

        context.buildConstraintViolationWithTemplate(
                        context.getDefaultConstraintMessageTemplate()
                )
                .addPropertyNode(endField)
                .addConstraintViolation();

        return false;
    }

    private LocalDate readDate(
            Object value,
            String fieldName
    ) {

        try {

            Method accessor = value.getClass()
                    .getMethod(fieldName);

            if (accessor.getReturnType() != LocalDate.class) {

                throw new ValidationException(
                        "Date range field must be LocalDate: "
                                + fieldName
                );
            }

            return (LocalDate) accessor.invoke(value);

        } catch (ReflectiveOperationException exception) {

            throw new ValidationException(
                    "Invalid date range field: " + fieldName,
                    exception
            );
        }
    }
}