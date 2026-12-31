package com.calibo.attendance.attendance.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/** One atomic policy for attendance-equivalent calculations. */
public record AttendanceCalculationPolicy(int lateCreditPercent, boolean countAbsence,
        ApprovedLeaveTreatment approvedLeaveTreatment) {

    public enum ApprovedLeaveTreatment { EXCLUDED, COUNT_AS_ABSENT, COUNT_AS_PRESENT }

    public static final AttendanceCalculationPolicy BRD_DEFAULT =
            new AttendanceCalculationPolicy(100, true, ApprovedLeaveTreatment.EXCLUDED);

    public AttendanceCalculationPolicy {
        if (lateCreditPercent < 0 || lateCreditPercent > 100 || approvedLeaveTreatment == null) {
            throw new IllegalArgumentException("Late credit must be a whole percentage from 0 to 100 and approved leave treatment is required");
        }
    }

    public static AttendanceCalculationPolicy fromValue(Object value) {
        if (!(value instanceof Map<?, ?> map)
                || !map.keySet().equals(Set.of("lateCreditPercent", "countAbsence", "approvedLeaveTreatment"))
                || !(map.get("lateCreditPercent") instanceof Number late)
                || !(map.get("countAbsence") instanceof Boolean count)
                || !(map.get("approvedLeaveTreatment") instanceof String leave)) {
            throw new IllegalArgumentException("Provide lateCreditPercent, countAbsence and approvedLeaveTreatment");
        }
        try {
            return new AttendanceCalculationPolicy(new BigDecimal(late.toString()).intValueExact(),
                    count, ApprovedLeaveTreatment.valueOf(leave));
        } catch (ArithmeticException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Late credit must be 0–100 (whole percent); approved leave must be EXCLUDED, COUNT_AS_ABSENT or COUNT_AS_PRESENT", e);
        }
    }

    public Map<String, Object> toValue() {
        return Map.of("lateCreditPercent", lateCreditPercent, "countAbsence", countAbsence,
                "approvedLeaveTreatment", approvedLeaveTreatment.name());
    }

    public BigDecimal lateCredit(BigDecimal fraction) {
        if (lateCreditPercent == 100) return fraction;
        if (lateCreditPercent == 0) return BigDecimal.ZERO;
        return fraction.multiply(BigDecimal.valueOf(lateCreditPercent)).movePointLeft(2);
    }
}
