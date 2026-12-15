package com.calibo.attendance.notification.dto;

import com.calibo.attendance.common.dto.PageResponse;

public record NotificationListResponse(

        NotificationSummaryResponse summary,

        PageResponse<NotificationResponse> notifications

) {
}