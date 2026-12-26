package com.crud.springboot_base.filter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;

/**
 * Converts string query parameter values to the declared Java type of a filterable field.
 */
final class FilterValueConverter {

    private static final Set<Class<?>> SUPPORTED_TYPES = Set.of(
            String.class,
            Long.class,
            long.class,
            Integer.class,
            int.class,
            BigDecimal.class,
            Double.class,
            double.class,
            Boolean.class,
            boolean.class,
            Instant.class,
            LocalDate.class,
            UUID.class
    );

    private FilterValueConverter() {
        // utility class
    }

    static boolean isSupportedType(Class<?> type) {
        return type != null && (SUPPORTED_TYPES.contains(type) || type.isEnum());
    }

    static Class<?> normalizeType(Class<?> type) {
        if (type == long.class) {
            return Long.class;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        return type;
    }

    static Object convert(String parameterName, String rawValue, Class<?> targetType) {
        if (rawValue == null) {
            throw new InvalidFilterException(parameterName, "Value must not be null");
        }
        Class<?> normalized = normalizeType(targetType);
        if (normalized == String.class) {
            return rawValue;
        }
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidFilterException(
                    parameterName,
                    "Expected a " + normalized.getSimpleName() + " value but got an empty string"
            );
        }

        if (normalized == Long.class) {
            return parseLong(parameterName, trimmed);
        }
        if (normalized == Integer.class) {
            return parseInteger(parameterName, trimmed);
        }
        if (normalized == BigDecimal.class) {
            return parseBigDecimal(parameterName, trimmed);
        }
        if (normalized == Double.class) {
            return parseDouble(parameterName, trimmed);
        }
        if (normalized == Boolean.class) {
            return parseBoolean(parameterName, trimmed);
        }
        if (normalized == Instant.class) {
            return parseInstant(parameterName, trimmed);
        }
        if (normalized == LocalDate.class) {
            return parseLocalDate(parameterName, trimmed);
        }
        if (normalized == UUID.class) {
            return parseUuid(parameterName, trimmed);
        }
        if (normalized.isEnum()) {
            return parseEnum(parameterName, trimmed, normalized);
        }
        throw new IllegalArgumentException("Unsupported filter field type: " + targetType.getName());
    }

    private static Long parseLong(String parameterName, String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new InvalidFilterException(parameterName, "Invalid Long value: '" + value + "'", ex);
        }
    }

    private static Integer parseInteger(String parameterName, String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new InvalidFilterException(parameterName, "Invalid Integer value: '" + value + "'", ex);
        }
    }

    private static BigDecimal parseBigDecimal(String parameterName, String value) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw new InvalidFilterException(parameterName, "Invalid BigDecimal value: '" + value + "'", ex);
        }
    }

    private static Double parseDouble(String parameterName, String value) {
        try {
            Double parsed = Double.valueOf(value);
            if (!Double.isFinite(parsed)) {
                throw new InvalidFilterException(parameterName, "Invalid Double value: '" + value + "'");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new InvalidFilterException(parameterName, "Invalid Double value: '" + value + "'", ex);
        }
    }

    private static Boolean parseBoolean(String parameterName, String value) {
        if ("true".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        throw new InvalidFilterException(
                parameterName,
                "Invalid Boolean value: '" + value + "' (expected true or false)"
        );
    }

    private static Instant parseInstant(String parameterName, String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ex) {
            throw new InvalidFilterException(
                    parameterName,
                    "Invalid Instant value: '" + value + "' (expected ISO-8601 UTC instant)",
                    ex
            );
        }
    }

    private static LocalDate parseLocalDate(String parameterName, String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new InvalidFilterException(
                    parameterName,
                    "Invalid LocalDate value: '" + value + "' (expected YYYY-MM-DD)",
                    ex
            );
        }
    }

    private static UUID parseUuid(String parameterName, String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new InvalidFilterException(parameterName, "Invalid UUID value: '" + value + "'", ex);
        }
    }

    private static Object parseEnum(String parameterName, String value, Class<?> enumType) {
        Object[] constants = enumType.getEnumConstants();
        for (Object constant : constants) {
            Enum<?> enumConstant = (Enum<?>) constant;
            if (enumConstant.name().equals(value)) {
                return enumConstant;
            }
        }
        for (Object constant : constants) {
            Enum<?> enumConstant = (Enum<?>) constant;
            if (enumConstant.name().equalsIgnoreCase(value)) {
                return enumConstant;
            }
        }
        throw new InvalidFilterException(
                parameterName,
                "Invalid " + enumType.getSimpleName() + " value: '" + value + "'"
        );
    }
}
