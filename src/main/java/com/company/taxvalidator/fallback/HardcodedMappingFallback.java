package com.company.taxvalidator.fallback;

import com.company.taxvalidator.model.FieldMapping;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Provides a hardcoded reference mapping used when the AI {@code MappingAgent} is unavailable.
 * Based on the standard German tax claim field reference table.
 */
@Component
public class HardcodedMappingFallback {

    public List<FieldMapping> getMappings() {
        return List.of(
            new FieldMapping("Claim ID",          "Antrags_ID",                "Identification", "claimId"),
            new FieldMapping("Tax Year",           "Steuerjahr",                "Tax",            "year"),
            new FieldMapping("Taxpayer Name",      "Steuerpflichtiger_Name",    "Personal",       "text"),
            new FieldMapping("Tax Number",         "Steuernummer",              "Identification", "taxNo"),
            new FieldMapping("Claim Date",         "Antragsdatum",              "Dates",          "date"),
            new FieldMapping("Gross Income",       "Bruttoeinkommen",           "Financial",      "amount"),
            new FieldMapping("Tax Base",           "Bemessungsgrundlage",       "Tax",            "amount"),
            new FieldMapping("Tax Rate (%)",       "Steuersatz",                "Tax",            "rate"),
            new FieldMapping("Tax Amount",         "Steuerbetrag",              "Financial",      "amount"),
            new FieldMapping("Deductions",         "Abzuege",                   "Financial",      "amount"),
            new FieldMapping("Refund Amount",      "Erstattungsbetrag",         "Financial",      "amount"),
            new FieldMapping("Claim Status",       "Antragsstatus",             "Status",         "status"),
            new FieldMapping("Submission Date",    "Einreichungsdatum",         "Dates",          "date"),
            new FieldMapping("Processing Office",  "Bearbeitungsamt",           "Administration", "text"),
            new FieldMapping("Reference Number",   "Referenznummer",            "Identification", "refNo")
        );
    }
}
