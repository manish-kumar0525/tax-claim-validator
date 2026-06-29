package com.company.taxvalidator.controller;

import com.company.taxvalidator.model.ValidationReport;
import com.company.taxvalidator.service.ReportExportService;
import com.company.taxvalidator.service.ValidationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ValidationController.class)
class ValidationControllerTest {

    @Autowired MockMvc mockMvc;

    @MockBean ValidationService validationService;
    @MockBean ReportExportService reportExportService;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void validateEndpointReturnsReport() throws Exception {
        ValidationReport report = new ValidationReport();
        report.setJobId("val-20240315-00001");
        report.setAiProvider("anthropic");
        report.setSummary(new ValidationReport.Summary(2, 2, 0, 0, 0));
        report.setResults(List.of());
        report.setExecutiveSummary("All fields passed.");

        when(validationService.validate(any(), any())).thenReturn(report);

        MockMultipartFile excelFile = new MockMultipartFile(
                "excel", "test.xlsx", "application/vnd.ms-excel", new byte[]{});
        MockMultipartFile xmlFile = new MockMultipartFile(
                "xml", "test.xml", "application/xml", new byte[]{});

        mockMvc.perform(multipart("/api/validate")
                        .file(excelFile)
                        .file(xmlFile))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.jobId").value("val-20240315-00001"))
               .andExpect(jsonPath("$.aiProvider").value("anthropic"))
               .andExpect(jsonPath("$.summary.passRate").value(100));
    }
}
