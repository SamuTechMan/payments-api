package com.payments.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Value("${gateway.api.url}")
    private String gatewayBaseUrl;

    @Value("${gateway.api.token}")
    private String gatewayToken;

    @Bean
    public RestClient gatewayRestClient() {
        SimpleClientHttpRequestFactory baseFactory = new SimpleClientHttpRequestFactory();
        baseFactory.setConnectTimeout(10_000);
        baseFactory.setReadTimeout(10_000);

        String normalizedBaseUrl = gatewayBaseUrl.trim().endsWith("/")
                ? gatewayBaseUrl.trim()
                : gatewayBaseUrl.trim() + "/";

        return RestClient.builder()
                .requestFactory(new BufferingClientHttpRequestFactory(baseFactory))
                .baseUrl(normalizedBaseUrl)
                .defaultHeader("Authorization", "Bearer " + gatewayToken.trim())
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("User-Agent", "curl/8.0.0")
                .build();
    }
}
