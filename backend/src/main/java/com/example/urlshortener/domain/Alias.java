package com.example.urlshortener.domain;

import java.util.Set;
import java.util.regex.Pattern;

public record Alias(String value) {

    public static final int MAX_LENGTH = 64;

    private static final Pattern VALID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Set<String> RESERVED = Set.of("shorten", "urls");

    public Alias {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Alias must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Alias must be at most " + MAX_LENGTH + " characters long");
        }
        if (!VALID_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Alias must contain only letters, digits, '-' or '_'");
        }
        if (RESERVED.contains(value.toLowerCase())) {
            throw new IllegalArgumentException(
                    "Alias '" + value + "' is reserved");
        }
    }

    public static Alias of(String value) {
        return new Alias(value);
    }
}
