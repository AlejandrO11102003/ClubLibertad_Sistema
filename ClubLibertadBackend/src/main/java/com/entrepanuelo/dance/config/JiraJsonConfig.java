package com.entrepanuelo.dance.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JiraJsonConfig {

    @Bean
    public ObjectMapper jiraObjectMapper() {
        return new ObjectMapper();
    }
}
