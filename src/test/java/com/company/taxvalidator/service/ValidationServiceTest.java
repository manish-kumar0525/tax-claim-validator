package com.company.taxvalidator.service;

import com.company.taxvalidator.agent.*;
import com.company.taxvalidator.fallback.HardcodedMappingFallback;
import com.company.taxvalidator.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValidationServiceTest {

    @Mock ExcelParserService excelParser;
    @Mock XmlParserService xmlParser;
    @Mock MappingAgent mappingAgent;
    @Mock ValidationAgent validationAgent;
    @Mock ExplanationAgent explanationAgent;
    @Mock SummaryAgent summaryAgent;
    @Mock Environment environment;

    private ValidationService sut;

    @BeforeEach
    void setup() {
        sut = new ValidationService(excelParser, xmlParser, mappingAgent,
                validationAgent, explanationAgent, summaryAgent, environment);
    }

    @Test
    void buildsSummaryFromResults() throws Exception {
        // arrange
        Map<String, String> excelData = Map.of("Claim ID", "CLM-001", "Tax Year", "2023");
        Map<String, String> xmlData   = Map.of("Antrags_ID", "CLM-001", "Steuerjahr", "2024");

        List<FieldMapping> mappings = List.of(
                new FieldMapping("Claim ID", "Antrags_ID", "Identification", "claimId"),
                new FieldMapping("Tax Year", "Steuerjahr", "Tax", "year"));

        List<ValidationResult> results = List.of(
                resultWith("Claim ID", ValidationStatus.OK),
                resultWith("Tax Year", ValidationStatus.MISMATCH));

        when(excelParser.parse(any())).thenReturn(excelData);
        when(xmlParser.parse(any())).thenReturn(xmlData);
        when(mappingAgent.map(any(), any())).thenReturn(mappings);
        when(validationAgent.validate(any(), any(), any())).thenReturn(results);
        doNothing().when(explanationAgent).explain(any());
        when(summaryAgent.summarise(any())).thenReturn("1 mismatch found.");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"anthropic"});

        // act
        ValidationReport report = sut.validate(null, null);

        // assert
        assertThat(report.getSummary().getPassed()).isEqualTo(1);
        assertThat(report.getSummary().getMismatches()).isEqualTo(1);
        assertThat(report.getAiProvider()).isEqualTo("anthropic");
        assertThat(report.getExecutiveSummary()).isEqualTo("1 mismatch found.");
        assertThat(report.getJobId()).startsWith("val-");
    }

    private ValidationResult resultWith(String field, ValidationStatus status) {
        ValidationResult r = new ValidationResult();
        r.setExcelColumn(field);
        r.setStatus(status);
        return r;
    }
}
