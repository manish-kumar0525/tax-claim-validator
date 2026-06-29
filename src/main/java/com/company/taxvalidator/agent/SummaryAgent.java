package com.company.taxvalidator.agent;

import com.company.taxvalidator.model.ValidationReport;
import com.company.taxvalidator.model.ValidationResult;
import com.company.taxvalidator.model.ValidationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Agent 4 — Generates a 2–3 sentence executive summary of the full validation run.
 */
@Component
public class SummaryAgent {

    private static final Logger log = LoggerFactory.getLogger(SummaryAgent.class);

    private final AiAgentPort aiAgentPort;

    @Value("classpath:prompts/summary-agent.st")
    private Resource promptTemplate;

    public SummaryAgent(AiAgentPort aiAgentPort) {
        this.aiAgentPort = aiAgentPort;
    }

    /**
     * Produce an executive summary for the given report.
     *
     * @param report report with results populated (summary counts already set)
     * @return 2–3 sentence plain-language summary
     */
    public String summarise(ValidationReport report) {
        try {
            String template = promptTemplate.getContentAsString(StandardCharsets.UTF_8);

            ValidationReport.Summary s = report.getSummary();
            String topIssues = report.getResults().stream()
                    .filter(r -> r.getStatus() != ValidationStatus.OK)
                    .limit(3)
                    .map(r -> String.format("%s (%s)", r.getExcelColumn(), r.getStatus()))
                    .collect(Collectors.joining(", "));

            String prompt = template
                    .replace("{totalFields}", String.valueOf(s.getTotalFields()))
                    .replace("{passed}", String.valueOf(s.getPassed()))
                    .replace("{mismatches}", String.valueOf(s.getMismatches()))
                    .replace("{missing}", String.valueOf(s.getMissing()))
                    .replace("{formatIssues}", String.valueOf(s.getFormatIssues()))
                    .replace("{passRate}", String.valueOf(s.getPassRate()))
                    .replace("{topIssues}", topIssues.isEmpty() ? "none" : topIssues);

            System.out.println("SummaryAgent prompt:\n" + prompt);
            String str = aiAgentPort.call(prompt);
            System.out.println("SummaryAgent response:\n" + str);
//            return aiAgentPort.call(prompt);

            return str;

        } catch (Exception e) {
            log.warn("SummaryAgent AI call failed ({}), using fallback summary.", e.getMessage());
            return buildFallbackSummary(report.getSummary());
        }
    }

    private String buildFallbackSummary(ValidationReport.Summary s) {
        int issues = s.getMismatches() + s.getMissing() + s.getFormatIssues();
        return String.format(
                "Validation completed. %d of %d fields passed (%d%% pass rate). " +
                "%d issue(s) found: %d mismatch(es), %d missing field(s), %d format issue(s).",
                s.getPassed(), s.getTotalFields(), s.getPassRate(),
                issues, s.getMismatches(), s.getMissing(), s.getFormatIssues());
    }
}
