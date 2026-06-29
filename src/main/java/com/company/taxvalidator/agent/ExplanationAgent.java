package com.company.taxvalidator.agent;

import com.company.taxvalidator.model.ValidationResult;
import com.company.taxvalidator.model.ValidationStatus;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Agent 3 — Generates plain-language explanations for non-OK validation results.
 * <p>
 * All non-OK fields are batched into a single API call to minimise latency and cost.
 * On failure, a generic fallback explanation is used.
 */
@Component
public class ExplanationAgent {

    private static final Logger log = LoggerFactory.getLogger(ExplanationAgent.class);

    private final AiAgentPort aiAgentPort;
    private final ObjectMapper objectMapper;

    @Value("classpath:prompts/explanation-agent.st")
    private Resource promptTemplate;

    public ExplanationAgent(AiAgentPort aiAgentPort, ObjectMapper objectMapper) {
        this.aiAgentPort = aiAgentPort;
        this.objectMapper = objectMapper;
    }

    /**
     * Enriches each non-OK result in-place with a plain-language explanation.
     *
     * @param results list of validation results (modified in-place)
     */
    public void explain(List<ValidationResult> results) {
        List<ValidationResult> nonOk = results.stream()
                .filter(r -> r.getStatus() != ValidationStatus.OK)
                .toList();

        if (nonOk.isEmpty()) return;

        try {
            String template = promptTemplate.getContentAsString(StandardCharsets.UTF_8);

            // Build a JSON array of fields to explain in one batch call
            StringBuilder sb = new StringBuilder();
            sb.append("Explain each of the following tax validation issues in one plain sentence (max 30 words). ");
            sb.append("Return ONLY a JSON array with objects containing \"excelCol\" and \"explanation\" keys.\n\n");
            sb.append("Issues:\n");
            for (ValidationResult r : nonOk) {
                sb.append(String.format(
                    "- Field: %s (XML: %s), Status: %s, Excel: %s, XML: %s, Category: %s\n",
                    r.getExcelColumn(), r.getXmlTag(), r.getStatus(),
                    r.getExcelValue(), r.getXmlValue(), r.getCategory()));
            }

            String response = aiAgentPort.call(sb.toString());
            String json = response.replaceAll("```json", "").replaceAll("```", "").trim();

            List<Map<String, String>> explanations = objectMapper.readValue(
                    json, new TypeReference<List<Map<String, String>>>() {});

            // Map explanations back to results by excelCol
            Map<String, String> explanationMap = new java.util.HashMap<>();
            for (Map<String, String> e : explanations) {
                explanationMap.put(e.get("excelCol"), e.get("explanation"));
            }
            for (ValidationResult r : nonOk) {
                String ex = explanationMap.get(r.getExcelColumn());
                r.setExplanation(ex != null ? ex : fallbackExplanation(r));
            }

        } catch (Exception e) {
            log.warn("ExplanationAgent AI call failed ({}), using fallback explanations.", e.getMessage());
            nonOk.forEach(r -> r.setExplanation(fallbackExplanation(r)));
        }
    }

    private String fallbackExplanation(ValidationResult r) {
        return switch (r.getStatus()) {
            case MISMATCH -> String.format(
                    "The value for '%s' differs between Excel (%s) and XML (%s).",
                    r.getExcelColumn(), r.getExcelValue(), r.getXmlValue());
            case MISSING_XML -> String.format(
                    "Field '%s' is present in the Excel file but missing from the XML.", r.getExcelColumn());
            case MISSING_EXCEL -> String.format(
                    "Field '%s' is present in the XML but not found in the Excel file.", r.getXmlTag());
            case FORMAT -> String.format(
                    "Field '%s' has a format difference between Excel and XML (values are equal).", r.getExcelColumn());
            default -> "";
        };
    }
}
