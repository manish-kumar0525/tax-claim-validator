package com.company.taxvalidator.agent;

import com.company.taxvalidator.model.FieldMapping;
import com.company.taxvalidator.model.ValidationResult;
import com.company.taxvalidator.model.ValidationStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Agent 2 — Deterministic field comparison (no AI call).
 * <p>
 * Normalises formats before comparing:
 * <ul>
 *   <li>Dates → {@code dd.MM.yyyy}</li>
 *   <li>Amounts → {@link BigDecimal} to 2 decimal places</li>
 *   <li>Text → trimmed, case-insensitive</li>
 * </ul>
 */
@Component
public class ValidationAgent {

    private static final DateTimeFormatter[] DATE_PARSERS = {
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("MM/dd/yyyy"),
        DateTimeFormatter.ofPattern("d.M.yyyy")
    };
    private static final DateTimeFormatter DATE_CANONICAL = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * Compare each mapped field pair and return a {@link ValidationResult} per field.
     *
     * @param mappings    field mappings produced by {@link MappingAgent}
     * @param excelData   map of Excel column → value
     * @param xmlData     map of XML tag → value
     * @return list of validation results
     */
    public List<ValidationResult> validate(List<FieldMapping> mappings,
                                           Map<String, String> excelData,
                                           Map<String, String> xmlData) {
        List<ValidationResult> results = new ArrayList<>();

        for (FieldMapping mapping : mappings) {
            String excelVal = excelData.get(mapping.getExcelCol());
            String xmlVal = xmlData.get(mapping.getXmlTag());

            ValidationResult result = new ValidationResult(
                    mapping.getExcelCol(), mapping.getXmlTag(), mapping.getCategory(),
                    excelVal, xmlVal, ValidationStatus.OK);

            if (excelVal == null && xmlVal == null) {
                result.setStatus(ValidationStatus.OK);
            } else if (excelVal == null) {
                result.setStatus(ValidationStatus.MISSING_EXCEL);
            } else if (xmlVal == null) {
                result.setStatus(ValidationStatus.MISSING_XML);
            } else {
                result.setStatus(compare(excelVal.trim(), xmlVal.trim(), mapping.getFmt()));
            }

            results.add(result);
        }

        return results;
    }

    private ValidationStatus compare(String excelVal, String xmlVal, String fmt) {
        return switch (fmt == null ? "text" : fmt) {
            case "date" -> compareDate(excelVal, xmlVal);
            case "amount", "rate" -> compareDecimal(excelVal, xmlVal);
            default -> excelVal.equalsIgnoreCase(xmlVal)
                    ? ValidationStatus.OK
                    : ValidationStatus.MISMATCH;
        };
    }

    private ValidationStatus compareDate(String excelVal, String xmlVal) {
        LocalDate excelDate = parseDate(excelVal);
        LocalDate xmlDate = parseDate(xmlVal);

        if (excelDate == null || xmlDate == null) {
            return excelVal.equalsIgnoreCase(xmlVal) ? ValidationStatus.OK : ValidationStatus.MISMATCH;
        }
        if (excelDate.equals(xmlDate)) {
            // Same date — check if the raw strings use different formats
            return excelVal.equals(xmlVal) ? ValidationStatus.OK : ValidationStatus.FORMAT;
        }
        return ValidationStatus.MISMATCH;
    }

    private ValidationStatus compareDecimal(String excelVal, String xmlVal) {
        try {
            // Normalise decimal separators (European comma → dot)
            BigDecimal a = new BigDecimal(excelVal.replace(',', '.'));
            BigDecimal b = new BigDecimal(xmlVal.replace(',', '.'));
            return a.compareTo(b) == 0 ? ValidationStatus.OK : ValidationStatus.MISMATCH;
        } catch (NumberFormatException e) {
            return excelVal.equalsIgnoreCase(xmlVal) ? ValidationStatus.OK : ValidationStatus.MISMATCH;
        }
    }

    private LocalDate parseDate(String value) {
        for (DateTimeFormatter fmt : DATE_PARSERS) {
            try {
                return LocalDate.parse(value, fmt);
            } catch (DateTimeParseException ignored) {}
        }
        return null;
    }
}
