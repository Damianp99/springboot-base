package com.crud.springboot_base.filter;

import java.util.Locale;
import java.util.Optional;

/**
 * Supported comparison operators for dynamic query filtering.
 */
public enum FilterOperator {

    EQ("eq"),
    LIKE("like"),
    GT("gt"),
    GTE("gte"),
    LT("lt"),
    LTE("lte"),
    IN("in"),
    BETWEEN("between");

    private final String suffix;

    FilterOperator(String suffix) {
        this.suffix = suffix;
    }

    /**
     * Returns the lowercase query parameter suffix for this operator (for example {@code gte}).
     *
     * @return query parameter suffix
     */
    public String suffix() {
        return suffix;
    }

    /**
     * Resolves an operator from its query parameter suffix, ignoring case.
     *
     * @param token candidate suffix token
     * @return matching operator, or empty when unrecognized
     */
    public static Optional<FilterOperator> fromSuffix(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String normalized = token.trim().toLowerCase(Locale.ROOT);
        for (FilterOperator operator : values()) {
            if (operator.suffix.equals(normalized)) {
                return Optional.of(operator);
            }
        }
        return Optional.empty();
    }
}
