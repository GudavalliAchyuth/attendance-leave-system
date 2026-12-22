package com.calibo.attendance.auth.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryEmailTest {
    @Test
    void resetButtonKeepsFragmentAndHidesUrl() {
        String link = "https://academy.invalid/reset-password#token=" + "a".repeat(43) + "." + "b".repeat(43);
        String html = OtpMailer.resetHtml(link);
        assertTrue(html.contains("href=\"" + link + "\""));
        assertTrue(html.contains(">Reset password</a>"));
        assertTrue(html.contains("15 minutes"));
        assertFalse(html.replaceAll("<[^>]*>", "").contains(link));
        assertFalse(OtpMailer.resetHtml(link + "\" onclick=\"invalid").contains("\" onclick="));
    }
}
