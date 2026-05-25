package com.example.urlshortener.domain;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

public record FullUrl(String value) {

    public static final int MAX_LENGTH = 2048;

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    public FullUrl {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("URL must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "URL must be at most " + MAX_LENGTH + " characters long");
        }

        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("URL is malformed: " + value, e);
        }

        String scheme = uri.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase())) {
            throw new IllegalArgumentException(
                    "URL must use the http or https scheme");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException(
                    "URL must include a host");
        }
    }

    public static FullUrl of(String value) {
        return new FullUrl(value);
    }
}
