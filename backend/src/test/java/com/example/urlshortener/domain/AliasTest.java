package com.example.urlshortener.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AliasTest {

    @Test
    void acceptsAlphanumericValue() {
        assertThat(Alias.of("abc123").value()).isEqualTo("abc123");
    }

    @Test
    void acceptsHyphenAndUnderscore() {
        assertThat(Alias.of("my-custom_alias").value()).isEqualTo("my-custom_alias");
    }

    @Test
    void acceptsValueAtMaxLength() {
        String value = "a".repeat(64);
        assertThat(Alias.of(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void rejectsNullOrBlank(String value) {
        assertThatThrownBy(() -> Alias.of(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
    }

    @ParameterizedTest
    @ValueSource(strings = {"has space", "with/slash", "with.dot", "with?query", "a+b", "emoji-rocket!"})
    void rejectsInvalidCharacters(String value) {
        assertThatThrownBy(() -> Alias.of(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("letters, digits");
    }

    @Test
    void rejectsValueLongerThanMaxLength() {
        String tooLong = "a".repeat(65);
        assertThatThrownBy(() -> Alias.of(tooLong))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 64");
    }

    @ParameterizedTest
    @ValueSource(strings = {"shorten", "urls", "SHORTEN", "Urls"})
    void rejectsReservedWords(String value) {
        assertThatThrownBy(() -> Alias.of(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reserved");
    }

    @Test
    void equalityIsBasedOnValue() {
        assertThat(Alias.of("abc")).isEqualTo(Alias.of("abc"));
        assertThat(Alias.of("abc")).isNotEqualTo(Alias.of("xyz"));
        assertThat(Alias.of("abc")).hasSameHashCodeAs(Alias.of("abc"));
    }
}
