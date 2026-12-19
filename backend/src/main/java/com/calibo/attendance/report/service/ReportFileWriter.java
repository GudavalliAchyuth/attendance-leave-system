
package com.calibo.attendance.report.service;

import com.calibo.attendance.report.dto.ReportExportFormat;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class ReportFileWriter {

    public byte[] write(
            ReportExportFormat format,
            List<String> headers,
            List<List<Object>> rows) {

        return switch (format) {
            case CSV -> writeCsv(headers, rows);
            case EXCEL -> writeExcel(headers, rows);
        };
    }

    private byte[] writeCsv(
            List<String> headers,
            List<List<Object>> rows) {

        StringBuilder csv = new StringBuilder();

        // UTF-8 BOM for Excel compatibility.
        csv.append('\uFEFF');

        appendCsvRow(csv, headers);

        for (List<Object> row : rows) {
            appendCsvRow(csv, row);
        }

        return csv.toString()
                .getBytes(StandardCharsets.UTF_8);
    }

    private void appendCsvRow(
            StringBuilder csv,
            List<?> values) {

        for (int i = 0; i < values.size(); i++) {

            if (i > 0) {
                csv.append(',');
            }

            csv.append(escapeCsv(values.get(i)));
        }

        csv.append("\r\n");
    }

    private String escapeCsv(Object value) {

        if (value == null) {
            return "\"\"";
        }

        String text = value.toString();

        if (!(value instanceof Number)) {

            String stripped = text.stripLeading();

            if (text.startsWith("\t")
                    || text.startsWith("\r")
                    || text.startsWith("\n")
                    || (!stripped.isEmpty()
                        && "=+-@".indexOf(
                                stripped.charAt(0)) >= 0)) {

                text = "'" + text;
            }
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private byte[] writeExcel(
            List<String> headers,
            List<List<Object>> rows) {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Report");

            Font headerFont = workbook.createFont();

            headerFont.setBold(true);
            headerFont.setColor(
                    IndexedColors.WHITE.getIndex());

            CellStyle headerStyle =
                    workbook.createCellStyle();

            headerStyle.setFont(headerFont);

            headerStyle.setFillForegroundColor(
                    IndexedColors.DARK_BLUE.getIndex());

            headerStyle.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);

            for (int i = 0; i < headers.size(); i++) {

                Cell cell = headerRow.createCell(i);

                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;

            for (List<Object> values : rows) {

                Row row = sheet.createRow(rowIndex++);

                for (int i = 0; i < values.size(); i++) {

                    Cell cell = row.createCell(i);

                    Object value = values.get(i);

                    if (value == null) {

                        cell.setBlank();

                    } else if (value instanceof Number number) {

                        cell.setCellValue(
                                number.doubleValue());

                    } else if (value instanceof Boolean bool) {

                        cell.setCellValue(bool);

                    } else {

                        // Always write user text as a string.
                        cell.setCellValue(value.toString());
                    }
                }
            }

            sheet.createFreezePane(0, 1);

            if (!headers.isEmpty()) {

                sheet.setAutoFilter(
                        new org.apache.poi.ss.util.CellRangeAddress(
                                0,
                                rows.size(),
                                0,
                                headers.size() - 1));
            }

            for (int i = 0; i < headers.size(); i++) {

                sheet.autoSizeColumn(i);

                sheet.setColumnWidth(
                        i,
                        Math.min(
                                sheet.getColumnWidth(i) + 512,
                                15000));
            }

            workbook.write(output);

            return output.toByteArray();

        } catch (IOException exception) {

            throw new UncheckedIOException(
                    "Unable to generate Excel report",
                    exception);
        }
    }
}
