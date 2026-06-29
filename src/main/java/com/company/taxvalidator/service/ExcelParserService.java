package com.company.taxvalidator.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

/**
 * Parses an uploaded {@code .xlsx} file and extracts the first data row as a map of
 * column header → cell value. Only raw field names and values are extracted;
 * no full file content is passed to AI agents.
 */
@Service
public class ExcelParserService {

    /**
     * Extract column headers and first-row values from the first sheet.
     *
     * @param file uploaded Excel file
     * @return map of column header → string value
     * @throws IOException if the file cannot be read or is not a valid .xlsx
     */
    public Map<String, String> parse(MultipartFile file) throws IOException {
        Map<String, String> data = new LinkedHashMap<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            Row dataRow = sheet.getRow(1);

            if (headerRow == null) {
                throw new IllegalArgumentException("Excel file has no header row.");
            }

            DataFormatter formatter = new DataFormatter();

            for (Cell headerCell : headerRow) {
                String header = headerCell.getStringCellValue().trim();
                if (header.isEmpty()) continue;

                String value = "";
                if (dataRow != null) {
                    Cell dataCell = dataRow.getCell(headerCell.getColumnIndex());
                    if (dataCell != null) {
                        value = formatter.formatCellValue(dataCell).trim();
                    }
                }
                data.put(header, value);
            }
        }

        return data;
    }

    /**
     * Extract only the column header names (for use by the MappingAgent).
     */
    public List<String> parseHeaders(MultipartFile file) throws IOException {
        return new ArrayList<>(parse(file).keySet());
    }
}
