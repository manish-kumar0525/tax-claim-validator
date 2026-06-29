package com.company.taxvalidator.agent;

import com.company.taxvalidator.fallback.HardcodedMappingFallback;
import com.company.taxvalidator.model.FieldMapping;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Agent 1 — Dynamically maps Excel column headers to XML tag names using an LLM.
 * Falls back to {@link HardcodedMappingFallback} if the AI call fails or returns invalid JSON.
 */
@Component
public class MappingAgent {

    private static final Logger log = LoggerFactory.getLogger(MappingAgent.class);

    private final AiAgentPort aiAgentPort;
    private final HardcodedMappingFallback fallback;
    private final ObjectMapper objectMapper;

    @Value("classpath:prompts/mapping-agent.st")
    private Resource promptTemplate;

    public MappingAgent(AiAgentPort aiAgentPort,
                        HardcodedMappingFallback fallback,
                        ObjectMapper objectMapper) {
        this.aiAgentPort = aiAgentPort;
        this.fallback = fallback;
        this.objectMapper = objectMapper;
    }

    /**
     * Map Excel headers to XML tags.
     *
     * @param excelHeaders list of column headers from the Excel file
     * @param xmlTags      list of tag names from the XML file
     * @return list of {@link FieldMapping} objects
     */
    public List<FieldMapping> map(List<String> excelHeaders, List<String> xmlTags) {
        try {
            String template = promptTemplate.getContentAsString(StandardCharsets.UTF_8);
            String prompt = template
                    .replace("{excelHeaders}", String.join(", ", excelHeaders))
                    .replace("{xmlTags}", String.join(", ", xmlTags));

            String response = aiAgentPort.call(prompt);
            // Strip any accidental markdown fences
            String json = response.replaceAll("```json", "").replaceAll("```", "").trim();
//            objectMapper.configure(StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION.mappedFeature(), true);
            return objectMapper.readValue(json, new TypeReference<List<FieldMapping>>() {});

        } catch (Exception e) {
            log.warn("MappingAgent AI call failed ({}), falling back to hardcoded mappings.", e.getMessage());
            return fallback.getMappings();
        }
    }

    /** Load prompt template text (exposed for testing). */
    String loadTemplate() throws IOException {
        return promptTemplate.getContentAsString(StandardCharsets.UTF_8);
    }
}
