package com.example.urlshortener.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShortenRequest(
        @NotBlank(message = "fullUrl must not be blank") String fullUrl,
        String customAlias) {
}
