package com.company.taxvalidator.model;

import java.util.List;

/**
 * Top-level response object returned by POST /api/validate.
 */
public class ValidationReport {

    private String jobId;
    private String aiProvider;
    private Summary summary;
    private String executiveSummary;
    private List<ValidationResult> results;

    public ValidationReport() {}

    // --- Summary inner class ---

    public static class Summary {
        private int totalFields;
        private int passed;
        private int mismatches;
        private int missing;
        private int formatIssues;
        private int passRate;

        public Summary() {}

        public Summary(int totalFields, int passed, int mismatches, int missing, int formatIssues) {
            this.totalFields = totalFields;
            this.passed = passed;
            this.mismatches = mismatches;
            this.missing = missing;
            this.formatIssues = formatIssues;
            this.passRate = totalFields > 0 ? (passed * 100 / totalFields) : 0;
        }

        public int getTotalFields() { return totalFields; }
        public void setTotalFields(int totalFields) { this.totalFields = totalFields; }

        public int getPassed() { return passed; }
        public void setPassed(int passed) { this.passed = passed; }

        public int getMismatches() { return mismatches; }
        public void setMismatches(int mismatches) { this.mismatches = mismatches; }

        public int getMissing() { return missing; }
        public void setMissing(int missing) { this.missing = missing; }

        public int getFormatIssues() { return formatIssues; }
        public void setFormatIssues(int formatIssues) { this.formatIssues = formatIssues; }

        public int getPassRate() { return passRate; }
        public void setPassRate(int passRate) { this.passRate = passRate; }
    }

    // --- Getters / Setters ---

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }

    public String getAiProvider() { return aiProvider; }
    public void setAiProvider(String aiProvider) { this.aiProvider = aiProvider; }

    public Summary getSummary() { return summary; }
    public void setSummary(Summary summary) { this.summary = summary; }

    public String getExecutiveSummary() { return executiveSummary; }
    public void setExecutiveSummary(String executiveSummary) { this.executiveSummary = executiveSummary; }

    public List<ValidationResult> getResults() { return results; }
    public void setResults(List<ValidationResult> results) { this.results = results; }
}
