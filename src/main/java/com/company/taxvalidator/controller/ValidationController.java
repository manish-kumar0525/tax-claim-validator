package com.company.taxvalidator.controller;

import com.company.taxvalidator.model.ValidationReport;
import com.company.taxvalidator.service.ReportExportService;
import com.company.taxvalidator.service.ValidationService;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * REST API controller exposing validation endpoints to the frontend.
 *
 * <ul>
 *   <li>POST /api/validate — Upload Excel + XML and run validation</li>
 *   <li>GET  /api/validate/{jobId}/report — Download CSV report</li>
 *   <li>GET  /api/health — Health check</li>
 *   <li>GET  /api/config/provider — Active AI provider name</li>
 * </ul>
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ValidationController {

    private final ValidationService validationService;
    private final ReportExportService reportExportService;
    private final Environment environment;

    // In-memory store for completed reports (keyed by jobId)
    // In production, replace with a proper cache or database
    private final java.util.concurrent.ConcurrentHashMap<String, ValidationReport> reportStore =
            new java.util.concurrent.ConcurrentHashMap<>();

    public ValidationController(ValidationService validationService,
                                ReportExportService reportExportService,
                                Environment environment) {
        this.validationService = validationService;
        this.reportExportService = reportExportService;
        this.environment = environment;
    }

    /**
     * Upload Excel + XML files and run the full AI validation pipeline.
     */
    @PostMapping(value = "/validate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ValidationReport> validate(
            @RequestPart("excel") MultipartFile excelFile,
            @RequestPart("xml") MultipartFile xmlFile) throws Exception {

        ValidationReport report = validationService.validate(excelFile, xmlFile);
        reportStore.put(report.getJobId(), report);
        return ResponseEntity.ok(report);
    }

    /**
     * Download a CSV export of a completed validation report.
     */
    @GetMapping("/validate/{jobId}/report")
    public ResponseEntity<byte[]> downloadReport(@PathVariable String jobId) throws Exception {
        ValidationReport report = reportStore.get(jobId);
        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        byte[] csv = reportExportService.toCsv(report);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"validation-" + jobId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv);
    }

    /**
     * Simple health check endpoint.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    /**
     * Returns the currently active AI provider name.
     */
    @GetMapping("/config/provider")
    public ResponseEntity<Map<String, String>> provider() {
        String[] profiles = environment.getActiveProfiles();
        String provider = profiles.length > 0 ? profiles[0] : "default";
        return ResponseEntity.ok(Map.of("provider", provider));
    }
}
