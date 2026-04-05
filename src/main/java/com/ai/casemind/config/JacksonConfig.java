package com.ai.casemind.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class JacksonConfig {

    private final ObjectMapper objectMapper;

    @PostConstruct
    public void setupMixIn() {
        // Fix for "Unrecognized request argument supplied: extra_body"
        // This occurs when Spring AI sends extra fields that the current OpenAI API version rejects.
        objectMapper.addMixIn(Object.class, IgnoreExtraBodyMixin.class);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private abstract static class IgnoreExtraBodyMixin {}
}
