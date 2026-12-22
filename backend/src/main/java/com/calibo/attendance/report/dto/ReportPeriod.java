package com.calibo.attendance.report.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;

public record ReportPeriod(LocalDate from, LocalDate to) {
    public ReportPeriod {
        if (from == null || to == null || to.isBefore(from)) throw new IllegalArgumentException();
    }

    public boolean overlaps(LocalDate first, LocalDate last) {
        return !first.isAfter(to) && (last == null || !last.isBefore(from));
    }

    public String label() {
        return from.equals(to) ? from.toString() : from + " to " + to;
    }

    // The calendar has at most 31 dates. Collapse only consecutive dates.
    public static List<ReportPeriod> ranges(SortedSet<LocalDate> days) {
        List<ReportPeriod> result = new ArrayList<>();
        LocalDate start = null;
        LocalDate last = null;
        for (var day : days) {
            if (last != null && !day.equals(last.plusDays(1))) {
                result.add(new ReportPeriod(start, last));
                start = null;
            }
            if (start == null) start = day;
            last = day;
        }
        if (last != null) result.add(new ReportPeriod(start, last));
        return List.copyOf(result);
    }
}
