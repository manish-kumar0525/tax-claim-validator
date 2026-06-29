package com.company.taxvalidator.service;

import com.company.taxvalidator.agent.ExplanationAgent;
import com.company.taxvalidator.agent.MappingAgent;
import com.company.taxvalidator.agent.SummaryAgent;
import com.company.taxvalidator.agent.ValidationAgent;
import com.company.taxvalidator.model.FieldMapping;
import com.company.taxvalidator.model.ValidationReport;
import com.company.taxvalidator.model.ValidationResult;
import com.company.taxvalidator.model.ValidationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Orchestrates the 4-agent validation pipeline:
 * <ol>
 *   <li>{@link MappingAgent} — map Excel headers → XML tags</li>
 *   <li>{@link ValidationAgent} — compare field values deterministically</li>
 *   <li>{@link ExplanationAgent} — explain non-OK results in plain language</li>
 *   <li>{@link SummaryAgent} — generate executive summary</li>
 * </ol>
 */
@Service
public class ValidationService {

    private static final Logger log = LoggerFactory.getLogger(ValidationService.class);
    private static final AtomicLong JOB_COUNTER = new AtomicLong(1);

    private final ExcelParserService excelParser;
    private final XmlParserService xmlParser;
    private final MappingAgent mappingAgent;
    private final ValidationAgent validationAgent;
    private final ExplanationAgent explanationAgent;
    private final SummaryAgent summaryAgent;
    private final Environment environment;

    public ValidationService(ExcelParserService excelParser,
                             XmlParserService xmlParser,
                             MappingAgent mappingAgent,
                             ValidationAgent validationAgent,
                             ExplanationAgent explanationAgent,
                             SummaryAgent summaryAgent,
                             Environment environment) {
        this.excelParser = excelParser;
        this.xmlParser = xmlParser;
        this.mappingAgent = mappingAgent;
        this.validationAgent = validationAgent;
        this.explanationAgent = explanationAgent;
        this.summaryAgent = summaryAgent;
        this.environment = environment;
    }

    /**
     * Run a full validation pipeline on the uploaded files.
     *
     * @param excelFile uploaded Excel (.xlsx) file
     * @param xmlFile   uploaded XML file
     * @return completed {@link ValidationReport}
     */
    public ValidationReport validate(MultipartFile excelFile, MultipartFile xmlFile) throws Exception {
        String jobId = generateJobId();
        log.info("Starting validation job {}", jobId);

        // 1. Parse files
        Map<String, String> excelData = excelParser.parse(excelFile);
        Map<String, String> xmlData = xmlParser.parse(xmlFile);

        // 2. Map fields (Agent 1)
        List<String> excelHeaders = List.copyOf(excelData.keySet());
        List<String> xmlTags = List.copyOf(xmlData.keySet());
        List<FieldMapping> mappings = mappingAgent.map(excelHeaders, xmlTags);

        // 3. Validate field pairs (Agent 2 — deterministic)
        List<ValidationResult> results = validationAgent.validate(mappings, excelData, xmlData);

        // 4. Generate plain-language explanations (Agent 3)
        explanationAgent.explain(results);

        // 5. Build summary counts
        int passed = (int) results.stream().filter(r -> r.getStatus() == ValidationStatus.OK).count();
        int mismatches = (int) results.stream().filter(r -> r.getStatus() == ValidationStatus.MISMATCH).count();
        int missing = (int) results.stream()
                .filter(r -> r.getStatus() == ValidationStatus.MISSING_XML || r.getStatus() == ValidationStatus.MISSING_EXCEL)
                .count();
        int formatIssues = (int) results.stream().filter(r -> r.getStatus() == ValidationStatus.FORMAT).count();

        ValidationReport report = new ValidationReport();
        report.setJobId(jobId);
        report.setAiProvider(resolveActiveProvider());
        report.setSummary(new ValidationReport.Summary(results.size(), passed, mismatches, missing, formatIssues));
        report.setResults(results);

        // 6. Generate executive summary (Agent 4)
        String summary = summaryAgent.summarise(report);
        report.setExecutiveSummary(summary);

        log.info("Validation job {} complete: {}/{} fields passed.", jobId, passed, results.size());
        return report;
    }

    private String generateJobId() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return String.format("val-%s-%05d", date, JOB_COUNTER.getAndIncrement());
    }

    private String resolveActiveProvider() {
        String[] profiles = environment.getActiveProfiles();
        return profiles.length > 0 ? profiles[0] : "default";
    }
}
