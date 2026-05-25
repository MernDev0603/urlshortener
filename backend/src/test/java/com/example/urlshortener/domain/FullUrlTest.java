package com.example.urlshortener.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FullUrlTest {

    @Test
    void acceptsHttpUrl() {
        assertThat(FullUrl.of("http://example.com").value())
                .isEqualTo("http://example.com");
    }

    @Test
    void acceptsHttpsUrl() {
        assertThat(FullUrl.of("https://example.com").value())
                .isEqualTo("https://example.com");
    }

    @Test
    void acceptsUrlWithPathQueryAndFragment() {
        String url = "https://example.com:8080/some/path?a=1&b=2#section";
        assertThat(FullUrl.of(url).value()).isEqualTo(url);
    }

    @ParameterizedTest
    @ValueSource(strings = {"HTTP://example.com", "HTTPS://EXAMPLE.com", "Https://example.com"})
    void acceptsSchemeCaseInsensitive(String value) {
        assertThat(FullUrl.of(value).value()).isEqualTo(value);
    }

    @Test
    void acceptsUrlAtMaxLength() {
        String prefix = "https://example.com/";
        String url = prefix + "a".repeat(FullUrl.MAX_LENGTH - prefix.length());
        assertThat(FullUrl.of(url).value()).hasSize(FullUrl.MAX_LENGTH);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "   "})
    void rejectsNullOrBlank(String value) {
        assertThatThrownBy(() -> FullUrl.of(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com",
            "file:///etc/passwd",
            "javascript:alert(1)",
            "data:text/plain,hello"
    })
    void rejectsNonHttpSchemes(String value) {
        assertThatThrownBy(() -> FullUrl.of(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("http");
    }

    @Test
    void rejectsUrlWithoutScheme() {
        assertThatThrownBy(() -> FullUrl.of("example.com/path"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("http");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://exa mple.com",
            "not a url at all",
            "http://[invalid",
            "http:///nohost"
    })
    void rejectsMalformedOrHostlessUrls(String value) {
        assertThatThrownBy(() -> FullUrl.of(value))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsUrlLongerThanMaxLength() {
        String prefix = "https://example.com/";
        String tooLong = prefix + "a".repeat(FullUrl.MAX_LENGTH + 1 - prefix.length());
        assertThatThrownBy(() -> FullUrl.of(tooLong))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most " + FullUrl.MAX_LENGTH);
    }

    @Test
    void equalityIsBasedOnValue() {
        assertThat(FullUrl.of("https://example.com")).isEqualTo(FullUrl.of("https://example.com"));
        assertThat(FullUrl.of("https://example.com")).isNotEqualTo(FullUrl.of("https://other.com"));
        assertThat(FullUrl.of("https://example.com"))
                .hasSameHashCodeAs(FullUrl.of("https://example.com"));
    }
}
