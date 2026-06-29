package com.company.taxvalidator.model;

/**
 * Represents a mapping between an Excel column header and an XML tag name,
 * including the expected data format for that field.
 */
public class FieldMapping {

    private String excelCol;
    private String xmlTag;
    private String category;
    /** Format hint: date | amount | rate | text | taxNo | claimId | refNo | year | status */
    private String fmt;

    public FieldMapping() {}

    public FieldMapping(String excelCol, String xmlTag, String category, String fmt) {
        this.excelCol = excelCol;
        this.xmlTag = xmlTag;
        this.category = category;
        this.fmt = fmt;
    }

    public String getExcelCol() { return excelCol; }
    public void setExcelCol(String excelCol) { this.excelCol = excelCol; }

    public String getXmlTag() { return xmlTag; }
    public void setXmlTag(String xmlTag) { this.xmlTag = xmlTag; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getFmt() { return fmt; }
    public void setFmt(String fmt) { this.fmt = fmt; }
}
