package com.calibo.attendance.common.validation.validator;

import com.calibo.attendance.common.validation.annotation.ValidTimezone;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.ZoneId;
import java.util.Set;

public class TimezoneValidator
        implements ConstraintValidator<ValidTimezone, String> {

    private static final Set<String> AVAILABLE_TIMEZONES =
            Set.copyOf(ZoneId.getAvailableZoneIds());

    @Override
    public boolean isValid(
            String timezone,
            ConstraintValidatorContext context
    ) {

        if (timezone == null) {
            return true;
        }

        return AVAILABLE_TIMEZONES.contains(timezone);
    }
}