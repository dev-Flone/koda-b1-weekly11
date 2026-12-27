package com.example.HelpDeskManagementSystem.integration.notification;

import java.io.IOException;
import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(ExternalEmailProperties.class)
public class ExternalEmailClientConfiguration {

    @Bean
    public RestClient externalEmailRestClient(ExternalEmailProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.effectiveConnectTimeoutMs()))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(properties.effectiveReadTimeoutMs()));
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
    }

    @Bean
    public ExternalEmailClient externalEmailClient(RestClient externalEmailRestClient, ExternalEmailProperties properties) {
        return new ExternalEmailClient(externalEmailRestClient, properties);
    }
}
