package com.company.taxvalidator.service;

import com.company.taxvalidator.model.ValidationReport;
import com.company.taxvalidator.model.ValidationResult;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * Serialises a {@link ValidationReport} to CSV format for download.
 */
@Service
public class ReportExportService {

    private static final String CSV_HEADER =
            "Excel Column,XML Tag,Category,Excel Value,XML Value,Status,Explanation";

    /**
     * Generate a UTF-8 CSV byte array from the validation report.
     */
    public byte[] toCsv(ValidationReport report) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(baos, StandardCharsets.UTF_8))) {
            // BOM for Excel compatibility
            pw.print('﻿');
            pw.println(CSV_HEADER);

            for (ValidationResult r : report.getResults()) {
                pw.printf("%s,%s,%s,%s,%s,%s,%s%n",
                        escapeCsv(r.getExcelColumn()),
                        escapeCsv(r.getXmlTag()),
                        escapeCsv(r.getCategory()),
                        escapeCsv(r.getExcelValue()),
                        escapeCsv(r.getXmlValue()),
                        r.getStatus(),
                        escapeCsv(r.getExplanation()));
            }
        }
        return baos.toByteArray();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
