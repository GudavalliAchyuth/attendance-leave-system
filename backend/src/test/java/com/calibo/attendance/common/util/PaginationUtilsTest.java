package com.calibo.attendance.common.util;

import com.calibo.attendance.common.dto.PageResponse;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PaginationUtilsTest {

    @Test
    void shouldHaveCorrectDefaultConstants() {

        assertEquals(0, PaginationUtils.DEFAULT_PAGE);
        assertEquals(20, PaginationUtils.DEFAULT_SIZE);
        assertEquals(100, PaginationUtils.MAX_PAGE_SIZE);
    }

    @Test
    void shouldCreateDefaultPageable() {

        Pageable pageable = PaginationUtils.createPageable(
                PaginationUtils.DEFAULT_PAGE,
                PaginationUtils.DEFAULT_SIZE
        );

        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertTrue(pageable.getSort().isUnsorted());
    }

    @Test
    void shouldCreateCustomPageable() {

        Pageable pageable =
                PaginationUtils.createPageable(2, 50);

        assertEquals(2, pageable.getPageNumber());
        assertEquals(50, pageable.getPageSize());
        assertEquals(100L, pageable.getOffset());
    }

    @Test
    void shouldSupportAscendingSort() {

        Sort sort = Sort.by(
                Sort.Direction.ASC, "id"
        );

        Pageable pageable =
                PaginationUtils.createPageable(0, 20, sort);

        assertEquals(sort, pageable.getSort());
    }

    @Test
    void shouldSupportDescendingSort() {

        Sort sort = Sort.by(
                Sort.Direction.DESC, "createdAt"
        );

        Pageable pageable =
                PaginationUtils.createPageable(0, 20, sort);

        assertEquals(sort, pageable.getSort());
    }

    @Test
    void shouldRejectNegativePageIndex() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationUtils.createPageable(-1, 20)
        );
    }

    @Test
    void shouldRejectZeroPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationUtils.createPageable(0, 0)
        );
    }

    @Test
    void shouldRejectNegativePageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationUtils.createPageable(0, -10)
        );
    }

    @Test
    void shouldRejectExcessivePageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationUtils.createPageable(0, 101)
        );
    }

    @Test
    void shouldAcceptMinimumPageSize() {

        Pageable pageable =
                PaginationUtils.createPageable(0, 1);

        assertEquals(1, pageable.getPageSize());
    }

    @Test
    void shouldAcceptMaximumPageSize() {

        Pageable pageable =
                PaginationUtils.createPageable(0, 100);

        assertEquals(100, pageable.getPageSize());
    }

    @Test
    void shouldRejectNullSort() {

        assertThrows(
                NullPointerException.class,
                () -> PaginationUtils.createPageable(
                        0, 20, null
                )
        );
    }

    @Test
    void shouldConvertFirstPageToPageResponse() {

        Page<String> page = new PageImpl<>(
                List.of("Learner A", "Learner B"),
                PageRequest.of(0, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertEquals(
                List.of("Learner A", "Learner B"),
                response.content()
        );

        assertEquals(0, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
        assertEquals(3, response.totalPages());

        assertTrue(response.first());
        assertFalse(response.last());
        assertTrue(response.hasNext());
        assertFalse(response.hasPrevious());
    }

    @Test
    void shouldConvertLastPageToPageResponse() {

        Page<String> page = new PageImpl<>(
                List.of("Learner E"),
                PageRequest.of(2, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertEquals(2, response.page());
        assertEquals(1, response.content().size());
        assertEquals(3, response.totalPages());

        assertFalse(response.first());
        assertTrue(response.last());
        assertFalse(response.hasNext());
        assertTrue(response.hasPrevious());
    }

    @Test
    void shouldHandleEmptyPage() {

        Page<String> page =
                Page.empty(PageRequest.of(0, 20));

        PageResponse<String> response =
                PageResponse.from(page);

        assertTrue(response.content().isEmpty());
        assertEquals(0L, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
        assertFalse(response.hasNext());
        assertFalse(response.hasPrevious());
    }

    @Test
    void shouldPreventPageContentModification() {

        Page<String> page = new PageImpl<>(
                List.of("Learner A")
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.content().add("Learner B")
        );
    }

    @Test
    void shouldProtectContentFromExternalModification() {

        List<String> content = new ArrayList<>();

        content.add("Learner A");

        PageResponse<String> response =
                new PageResponse<>(
                        content,
                        0,
                        20,
                        1,
                        1,
                        true,
                        true,
                        false,
                        false
                );

        content.clear();

        assertEquals(1, response.content().size());
        assertEquals(
                "Learner A",
                response.content().get(0)
        );
    }
}