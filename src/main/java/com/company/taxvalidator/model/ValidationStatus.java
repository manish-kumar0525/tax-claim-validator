package com.company.taxvalidator.model;

/**
 * Possible outcomes for a single field comparison.
 */
public enum ValidationStatus {
    /** Values match. */
    OK,
    /** Values are present on both sides but differ. */
    MISMATCH,
    /** Field is present in XML but missing from the Excel template. */
    MISSING_EXCEL,
    /** Field is present in Excel but missing from the generated XML. */
    MISSING_XML,
    /** Values are logically equal but use different formats (e.g. date pattern). */
    FORMAT
}
