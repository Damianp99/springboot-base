package com.crud.springboot_base.filter;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilterValueConverterTest {

    enum SampleStatus {
        OPEN,
        CLOSED
    }

    @Test
    void convertsAllSupportedTypes() {
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        assertThat(FilterValueConverter.convert("name", "Spring Boot", String.class)).isEqualTo("Spring Boot");
        assertThat(FilterValueConverter.convert("qty", " 42 ", Long.class)).isEqualTo(42L);
        assertThat(FilterValueConverter.convert("qty", "42", long.class)).isEqualTo(42L);
        assertThat(FilterValueConverter.convert("priority", "7", Integer.class)).isEqualTo(7);
        assertThat(FilterValueConverter.convert("priority", "7", int.class)).isEqualTo(7);
        assertThat(FilterValueConverter.convert("price", "19.95", BigDecimal.class))
                .isEqualTo(new BigDecimal("19.95"));
        assertThat(FilterValueConverter.convert("rating", "4.5", Double.class)).isEqualTo(4.5d);
        assertThat(FilterValueConverter.convert("rating", "4.5", double.class)).isEqualTo(4.5d);
        assertThat(FilterValueConverter.convert("active", "TRUE", Boolean.class)).isEqualTo(Boolean.TRUE);
        assertThat(FilterValueConverter.convert("active", "false", boolean.class)).isEqualTo(Boolean.FALSE);
        assertThat(FilterValueConverter.convert("createdAt", "2026-12-26T10:15:30Z", Instant.class))
                .isEqualTo(Instant.parse("2026-12-26T10:15:30Z"));
        assertThat(FilterValueConverter.convert("releaseDate", "2026-12-26", LocalDate.class))
                .isEqualTo(LocalDate.of(2026, 12, 26));
        assertThat(FilterValueConverter.convert("externalId", uuid.toString(), UUID.class)).isEqualTo(uuid);
        assertThat(FilterValueConverter.convert("status", "OPEN", SampleStatus.class)).isEqualTo(SampleStatus.OPEN);
        assertThat(FilterValueConverter.convert("status", "closed", SampleStatus.class)).isEqualTo(SampleStatus.CLOSED);
    }

    @Test
    void rejectsInvalidValuesWithInvalidFilterException() {
        assertThatThrownBy(() -> FilterValueConverter.convert("name", null, String.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("qty", "   ", Long.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("qty", "abc", Long.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("priority", "999999999999", Integer.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("price", "not-a-decimal", BigDecimal.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("rating", "NaN", Double.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("rating", "Infinity", Double.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("rating", "bad", Double.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("active", "yes", Boolean.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("publishedAt", "2026-12-26", Instant.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("releaseDate", "26/12/2026", LocalDate.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("externalId", "not-a-uuid", UUID.class))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> FilterValueConverter.convert("status", "UNKNOWN", SampleStatus.class))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void detectsSupportedAndUnsupportedTypes() {
        assertThat(FilterValueConverter.isSupportedType(String.class)).isTrue();
        assertThat(FilterValueConverter.isSupportedType(SampleStatus.class)).isTrue();
        assertThat(FilterValueConverter.isSupportedType(List.class)).isFalse();
        assertThat(FilterValueConverter.isSupportedType(null)).isFalse();
        assertThatThrownBy(() -> FilterValueConverter.convert("x", "v", Object.class))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
