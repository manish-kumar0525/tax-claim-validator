package com.company.taxvalidator.agent;

/**
 * Provider-agnostic abstraction over any LLM chat model.
 * <p>
 * Implementations are wired in {@link com.company.taxvalidator.config.AiProviderConfig}
 * using Spring AI's {@code ChatClient}. Switch providers by changing
 * {@code spring.profiles.active} in {@code application.yml}.
 */
@FunctionalInterface
public interface AiAgentPort {

    /**
     * Send a prompt to the configured LLM and return the text response.
     *
     * @param prompt the complete prompt string
     * @return the model's text response
     */
    String call(String prompt);
}
