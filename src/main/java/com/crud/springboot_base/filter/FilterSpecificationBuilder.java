package com.crud.springboot_base.filter;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Reusable, thread-safe builder that translates HTTP query parameters into a JPA
 * {@link Specification} using an explicit fail-closed allowlist.
 *
 * <p>Supported query parameter syntax:
 * <ul>
 *   <li>{@code field=value} or {@code field.eq=value} ({@link FilterOperator#EQ})</li>
 *   <li>{@code field.like=substring} ({@link FilterOperator#LIKE}, case-insensitive contains)</li>
 *   <li>{@code field.gt=value}, {@code field.gte=value}, {@code field.lt=value},
 *   {@code field.lte=value}</li>
 *   <li>{@code field.in=a,b,c} or repeated {@code field.in=a&field.in=b}</li>
 *   <li>{@code field.between=min,max} or repeated {@code field.between=min&field.between=max}</li>
 * </ul>
 *
 * <p>Standard Spring Data pagination parameters ({@code page}, {@code size}, {@code sort})
 * are ignored by default. Any other parameter not declared in the allowlist, or using a
 * disallowed operator, raises {@link InvalidFilterException} under the default
 * {@link DisallowedFilterPolicy#REJECT} policy.
 *
 * @param <E> target JPA entity type
 */
public final class FilterSpecificationBuilder<E> {

    public static final Set<String> DEFAULT_IGNORED_PARAMETERS = Set.of("page", "size", "sort");

    private final Map<String, FilterDefinition> allowedFilters;
    private final Set<String> ignoredParameters;
    private final DisallowedFilterPolicy disallowedFilterPolicy;

    private FilterSpecificationBuilder(Map<String, FilterDefinition> allowedFilters,
                                       Set<String> ignoredParameters,
                                       DisallowedFilterPolicy disallowedFilterPolicy) {
        this.allowedFilters = Collections.unmodifiableMap(new LinkedHashMap<>(allowedFilters));
        this.ignoredParameters = Collections.unmodifiableSet(new LinkedHashSet<>(ignoredParameters));
        this.disallowedFilterPolicy = disallowedFilterPolicy;
    }

    public static <E> Builder<E> builder() {
        return new Builder<>();
    }

    public Map<String, FilterDefinition> getAllowedFilters() {
        return allowedFilters;
    }

    public Set<String> getIgnoredParameters() {
        return ignoredParameters;
    }

    public DisallowedFilterPolicy getDisallowedFilterPolicy() {
        return disallowedFilterPolicy;
    }

    /**
     * Builds a {@link Specification} from servlet-style query parameters.
     *
     * @param queryParameters map of query parameter names to raw string values
     * @return specification combining all active filters with logical AND, or {@code null}
     * when no active filter parameters are present
     * @throws InvalidFilterException when a parameter violates the allowlist or fails type conversion
     */
    public Specification<E> build(Map<String, String[]> queryParameters) {
        if (queryParameters == null || queryParameters.isEmpty()) {
            return null;
        }

        List<FilterCriterion> criteria = new ArrayList<>();
        for (Map.Entry<String, String[]> entry : queryParameters.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank() || ignoredParameters.contains(key)) {
                continue;
            }
            List<String> rawValues = entry.getValue() == null
                    ? Collections.emptyList()
                    : Arrays.asList(entry.getValue());
            parseEntry(key, rawValues, criteria);
        }

        if (criteria.isEmpty()) {
            return null;
        }

        List<FilterCriterion> immutableCriteria = List.copyOf(criteria);
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>(immutableCriteria.size());
            for (FilterCriterion criterion : immutableCriteria) {
                predicates.add(toPredicate(criterion, root, cb));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /**
     * Convenience overload for single-value parameter maps.
     *
     * @param queryParameters map of parameter name to single value
     * @return combined specification, or {@code null} when no active filters are present
     */
    public Specification<E> buildFromSingleValues(Map<String, String> queryParameters) {
        if (queryParameters == null || queryParameters.isEmpty()) {
            return null;
        }
        Map<String, String[]> converted = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : queryParameters.entrySet()) {
            converted.put(entry.getKey(), entry.getValue() == null ? new String[0] : new String[]{entry.getValue()});
        }
        return build(converted);
    }

    /**
     * Convenience overload for Spring {@link MultiValueMap} query parameters.
     *
     * @param queryParameters multi-value query parameters
     * @return combined specification, or {@code null} when no active filters are present
     */
    public Specification<E> buildFromMultiValueMap(MultiValueMap<String, String> queryParameters) {
        if (queryParameters == null || queryParameters.isEmpty()) {
            return null;
        }
        Map<String, String[]> converted = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : queryParameters.entrySet()) {
            List<String> values = entry.getValue();
            converted.put(entry.getKey(), values == null ? new String[0] : values.toArray(String[]::new));
        }
        return build(converted);
    }

    private void parseEntry(String rawKey, List<String> rawValues, List<FilterCriterion> target) {
        ParsedParameter parsed = resolveParameter(rawKey);
        if (parsed == null) {
            return;
        }

        FilterDefinition definition = parsed.definition();
        FilterOperator operator = parsed.operator();

        if (!definition.supports(operator)) {
            if (disallowedFilterPolicy == DisallowedFilterPolicy.IGNORE) {
                return;
            }
            throw new InvalidFilterException(
                    rawKey,
                    "Operator '" + operator.suffix() + "' is not allowed for field '" + definition.getParameterName() + "'"
            );
        }

        if (operator == FilterOperator.IN) {
            List<Object> convertedValues = parseInValues(rawKey, rawValues, definition.getFieldType());
            target.add(new FilterCriterion(definition, operator, convertedValues));
            return;
        }

        if (operator == FilterOperator.BETWEEN) {
            List<Object> bounds = parseBetweenValues(rawKey, rawValues, definition.getFieldType());
            target.add(new FilterCriterion(definition, operator, bounds));
            return;
        }

        if (rawValues.isEmpty()) {
            throw new InvalidFilterException(rawKey, "Filter value is required");
        }
        for (String rawValue : rawValues) {
            Object converted = FilterValueConverter.convert(rawKey, rawValue, definition.getFieldType());
            target.add(new FilterCriterion(definition, operator, List.of(converted)));
        }
    }

    private ParsedParameter resolveParameter(String rawKey) {
        FilterDefinition direct = allowedFilters.get(rawKey);
        if (direct != null) {
            return new ParsedParameter(direct, FilterOperator.EQ);
        }

        int lastDot = rawKey.lastIndexOf('.');
        if (lastDot > 0 && lastDot < rawKey.length() - 1) {
            String baseName = rawKey.substring(0, lastDot);
            String suffix = rawKey.substring(lastDot + 1);
            FilterDefinition baseDefinition = allowedFilters.get(baseName);
            Optional<FilterOperator> parsedOperator = FilterOperator.fromSuffix(suffix);

            if (baseDefinition != null && parsedOperator.isPresent()) {
                return new ParsedParameter(baseDefinition, parsedOperator.get());
            }
            if (baseDefinition != null) {
                if (disallowedFilterPolicy == DisallowedFilterPolicy.IGNORE) {
                    return null;
                }
                throw new InvalidFilterException(rawKey, "Unsupported operator '" + suffix + "'");
            }
        }

        if (disallowedFilterPolicy == DisallowedFilterPolicy.IGNORE) {
            return null;
        }
        throw new InvalidFilterException(rawKey, "Filter parameter is not allowed");
    }

    private List<Object> parseInValues(String rawKey, List<String> rawValues, Class<?> fieldType) {
        List<String> tokens = splitCommaValues(rawValues);
        if (tokens.isEmpty()) {
            throw new InvalidFilterException(rawKey, "Operator 'in' requires at least one non-empty value");
        }
        List<Object> converted = new ArrayList<>(tokens.size());
        for (String token : tokens) {
            converted.add(FilterValueConverter.convert(rawKey, token, fieldType));
        }
        return converted;
    }

    private List<Object> parseBetweenValues(String rawKey, List<String> rawValues, Class<?> fieldType) {
        List<String> tokens = splitCommaValues(rawValues);
        if (tokens.size() != 2) {
            throw new InvalidFilterException(
                    rawKey,
                    "Operator 'between' requires exactly 2 values separated by a comma"
            );
        }
        Object lower = FilterValueConverter.convert(rawKey, tokens.get(0), fieldType);
        Object upper = FilterValueConverter.convert(rawKey, tokens.get(1), fieldType);
        return List.of(lower, upper);
    }

    private List<String> splitCommaValues(List<String> rawValues) {
        List<String> tokens = new ArrayList<>();
        for (String rawValue : rawValues) {
            if (rawValue == null) {
                continue;
            }
            String[] parts = rawValue.split(",", -1);
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    tokens.add(trimmed);
                }
            }
        }
        return tokens;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Predicate toPredicate(FilterCriterion criterion, Root<E> root, CriteriaBuilder cb) {
        Path<?> path = resolvePath(root, criterion.definition().getEntityPath());
        FilterOperator operator = criterion.operator();
        List<Object> values = criterion.values();

        return switch (operator) {
            case EQ -> cb.equal(path, values.get(0));
            case LIKE -> {
                String pattern = "%" + escapeLike(values.get(0).toString().toLowerCase(Locale.ROOT)) + "%";
                yield cb.like(cb.lower(path.as(String.class)), pattern, '\\');
            }
            case GT -> cb.greaterThan((Path<Comparable>) path, (Comparable) values.get(0));
            case GTE -> cb.greaterThanOrEqualTo((Path<Comparable>) path, (Comparable) values.get(0));
            case LT -> cb.lessThan((Path<Comparable>) path, (Comparable) values.get(0));
            case LTE -> cb.lessThanOrEqualTo((Path<Comparable>) path, (Comparable) values.get(0));
            case IN -> path.in(values);
            case BETWEEN -> cb.between((Path<Comparable>) path, (Comparable) values.get(0), (Comparable) values.get(1));
        };
    }

    private Path<?> resolvePath(Root<E> root, String entityPath) {
        String[] segments = entityPath.split("\\.");
        Path<?> path = root.get(segments[0]);
        for (int i = 1; i < segments.length; i++) {
            path = path.get(segments[i]);
        }
        return path;
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private record ParsedParameter(FilterDefinition definition, FilterOperator operator) {
    }

    private record FilterCriterion(FilterDefinition definition, FilterOperator operator, List<Object> values) {
    }

    /**
     * Fluent builder for {@link FilterSpecificationBuilder}.
     *
     * @param <E> target JPA entity type
     */
    public static final class Builder<E> {

        private final Map<String, FilterDefinition> allowedFilters = new LinkedHashMap<>();
        private final Set<String> ignoredParameters = new LinkedHashSet<>(DEFAULT_IGNORED_PARAMETERS);
        private DisallowedFilterPolicy disallowedFilterPolicy = DisallowedFilterPolicy.REJECT;

        private Builder() {
        }

        public Builder<E> allow(String field, Class<?> fieldType, FilterOperator... operators) {
            return allow(FilterDefinition.of(field, fieldType, operators));
        }

        public Builder<E> allow(String parameterName,
                                String entityPath,
                                Class<?> fieldType,
                                FilterOperator... operators) {
            return allow(FilterDefinition.of(parameterName, entityPath, fieldType, operators));
        }

        public Builder<E> allow(FilterDefinition definition) {
            Objects.requireNonNull(definition, "definition must not be null");
            allowedFilters.put(definition.getParameterName(), definition);
            return this;
        }

        public Builder<E> ignoreParameters(String... parameterNames) {
            if (parameterNames != null) {
                for (String name : parameterNames) {
                    if (name != null && !name.isBlank()) {
                        ignoredParameters.add(name.trim());
                    }
                }
            }
            return this;
        }

        public Builder<E> onDisallowed(DisallowedFilterPolicy policy) {
            this.disallowedFilterPolicy = Objects.requireNonNull(policy, "policy must not be null");
            return this;
        }

        public FilterSpecificationBuilder<E> build() {
            return new FilterSpecificationBuilder<>(allowedFilters, ignoredParameters, disallowedFilterPolicy);
        }
    }
}
