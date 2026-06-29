package com.company.taxvalidator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Binds application-level settings from {@code application.yml} under the {@code app} key.
 */
@Configuration
@ConfigurationProperties(prefix = "app.validation")
public class AppConfig {

    /** Fall back to hardcoded field mappings when AI agent is unavailable. */
    private boolean fallbackToHardcoded = true;

    /** Maximum number of fields processed in a single validation run. */
    private int maxFields = 100;

    public boolean isFallbackToHardcoded() {
        return fallbackToHardcoded;
    }

    public void setFallbackToHardcoded(boolean fallbackToHardcoded) {
        this.fallbackToHardcoded = fallbackToHardcoded;
    }

    public int getMaxFields() {
        return maxFields;
    }

    public void setMaxFields(int maxFields) {
        this.maxFields = maxFields;
    }
}
