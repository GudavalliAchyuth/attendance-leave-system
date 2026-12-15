package com.calibo.attendance.common.validation.validator;

import com.calibo.attendance.common.validation.annotation.ValidWorkingDays;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WorkingDaysValidator
        implements ConstraintValidator<
                ValidWorkingDays,
                List<?>
        > {

    @Override
    public boolean isValid(
            List<?> workingDays,
            ConstraintValidatorContext context
    ) {

        if (workingDays == null) {
            return true;
        }

        if (workingDays.isEmpty()
                || workingDays.size() > 7) {

            return false;
        }

        Set<Integer> uniqueDays = new HashSet<>();

        for (Object value : workingDays) {

            if (!(value instanceof Integer day)) {
                return false;
            }

            if (day < 1 || day > 7) {
                return false;
            }

            if (!uniqueDays.add(day)) {
                return false;
            }
        }

        return true;
    }
}