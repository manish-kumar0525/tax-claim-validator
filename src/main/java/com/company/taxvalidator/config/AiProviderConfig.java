package com.company.taxvalidator.config;

import com.company.taxvalidator.agent.AiAgentPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the provider-agnostic {@link AiAgentPort} to Spring AI's {@link ChatClient}.
 * <p>
 * Spring AI auto-configures {@link ChatClient.Builder} based on whichever provider
 * starter is on the classpath and which Spring profile is active.
 * Switching providers requires only changing {@code spring.profiles.active} in
 * {@code application.yml} — no code changes needed here.
 */
@Configuration
public class AiProviderConfig {

    @Bean
    public AiAgentPort aiAgentPort(ChatClient.Builder builder) {
        ChatClient client = builder.build();
        return prompt -> client.prompt()
                               .user(prompt)
                               .call()
                               .content();
    }
}
