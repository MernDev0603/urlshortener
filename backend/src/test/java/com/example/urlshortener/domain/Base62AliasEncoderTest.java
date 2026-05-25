package com.example.urlshortener.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Base62AliasEncoderTest {

    private final Base62AliasEncoder encoder = new Base62AliasEncoder();

    @ParameterizedTest
    @CsvSource({
            "0,  A",
            "1,  B",
            "25, Z",
            "26, a",
            "51, z",
            "52, 0",
            "61, 9",
            "62, BA",
            "3843, 99"
    })
    void encodesIdToExpectedBase62Alias(long id, String expected) {
        assertThat(encoder.encode(id).value()).isEqualTo(expected);
    }

    @Test
    void encodesOnlyBase62Characters() {
        for (long id = 0; id < 1_000; id++) {
            assertThat(encoder.encode(id).value()).matches("^[A-Za-z0-9]+$");
        }
    }

    @Test
    void encodingIsInjectiveSoTwoIdsNeverShareAnAlias() {
        Set<String> seen = new HashSet<>();
        for (long id = 0; id < 10_000; id++) {
            assertThat(seen.add(encoder.encode(id).value()))
                    .as("alias for id=%s collided with a previous one", id)
                    .isTrue();
        }
    }

    @Test
    void encodingIsDeterministic() {
        assertThat(encoder.encode(1234567L).value())
                .isEqualTo(encoder.encode(1234567L).value());
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, -42L, Long.MIN_VALUE})
    void rejectsNegativeIds(long id) {
        assertThatThrownBy(() -> encoder.encode(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");
    }
}
