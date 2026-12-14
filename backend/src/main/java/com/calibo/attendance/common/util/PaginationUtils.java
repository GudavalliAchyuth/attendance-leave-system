package com.calibo.attendance.common.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Objects;

public final class PaginationUtils {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private PaginationUtils() {
    }

    public static Pageable createPageable(
            int page,
            int size) {

        return createPageable(
                page,
                size,
                Sort.unsorted()
        );
    }

    public static Pageable createPageable(
            int page,
            int size,
            Sort sort) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page index must not be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and "
                            + MAX_PAGE_SIZE
            );
        }

        Objects.requireNonNull(
                sort,
                "Sort must not be null"
        );

        return PageRequest.of(page, size, sort);
    }
}