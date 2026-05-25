package com.example.urlshortener.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.lang.Nullable;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String publicBaseUrl,
        @Nullable List<String> corsAllowedOrigins) {

    public AppProperties {
        if (publicBaseUrl == null || publicBaseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "app.public-base-url must be configured");
        }
        if (publicBaseUrl.endsWith("/")) {
            publicBaseUrl = publicBaseUrl.substring(0, publicBaseUrl.length() - 1);
        }
    }

    public String buildShortUrl(String alias) {
        return publicBaseUrl + "/" + alias;
    }
}
