package com.calibo.attendance.leave.service;

import com.calibo.attendance.common.exception.BadRequestException;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Arrays;

record LeaveUpload(String extension, byte[] bytes) {
    static LeaveUpload read(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > 900 * 1024) {
            throw new BadRequestException("Choose a non-empty document up to 900 KB");
        }
        String name = file.getOriginalFilename();
        name = name == null ? "" : name.toLowerCase(Locale.ROOT);
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Cannot read document");
        }
        String type = file.getContentType();
        if (name.endsWith(".pdf") && "application/pdf".equals(type)
                && starts(data, "%PDF-") && data.length > 20
                && new String(data, Math.max(0, data.length - 1024),
                        Math.min(1024, data.length), StandardCharsets.ISO_8859_1)
                        .stripTrailing().endsWith("%%EOF")) {
            return new LeaveUpload("pdf", data);
        }
        if ((name.endsWith(".jpg") || name.endsWith(".jpeg")) && "image/jpeg".equals(type)
                && starts(data, "\u00ff\u00d8\u00ff") && data.length > 20
                && data[data.length - 2] == (byte) 0xff && data[data.length - 1] == (byte) 0xd9) {
            return new LeaveUpload("jpg", data);
        }
        if (name.endsWith(".png") && "image/png".equals(type)
                && starts(data, "\u0089PNG\r\n\032\n") && data.length > 40
                && new String(data, data.length - 8, 4, StandardCharsets.US_ASCII).equals("IEND")) {
            return new LeaveUpload("png", data);
        }
        throw new BadRequestException("Choose a valid PDF, PNG or JPEG document");
    }

    private static boolean starts(byte[] data, String signature) {
        byte[] header = signature.getBytes(StandardCharsets.ISO_8859_1);
        return data.length >= header.length
                && Arrays.equals(header, 0, header.length, data, 0, header.length);
    }
}
