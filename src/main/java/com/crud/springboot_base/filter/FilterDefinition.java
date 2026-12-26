package com.crud.springboot_base.filter;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable allowlist entry describing one filterable field, its JPA entity attribute
 * path, its Java type, and the operators permitted on it.
 */
public final class FilterDefinition {

    private final String parameterName;
    private final String entityPath;
    private final Class<?> fieldType;
    private final Set<FilterOperator> allowedOperators;

    public FilterDefinition(String parameterName,
                            String entityPath,
                            Class<?> fieldType,
                            Set<FilterOperator> allowedOperators) {
        if (parameterName == null || parameterName.isBlank()) {
            throw new IllegalArgumentException("parameterName must not be blank");
        }
        if (entityPath == null || entityPath.isBlank()) {
            throw new IllegalArgumentException("entityPath must not be blank");
        }
        Objects.requireNonNull(fieldType, "fieldType must not be null");
        if (!FilterValueConverter.isSupportedType(fieldType)) {
            throw new IllegalArgumentException("Unsupported filter field type: " + fieldType.getName());
        }
        if (allowedOperators == null || allowedOperators.isEmpty()) {
            throw new IllegalArgumentException("allowedOperators must contain at least one operator");
        }

        Class<?> normalizedType = FilterValueConverter.normalizeType(fieldType);
        EnumSet<FilterOperator> operatorsCopy = EnumSet.copyOf(allowedOperators);
        if (operatorsCopy.contains(FilterOperator.LIKE) && normalizedType != String.class) {
            throw new IllegalArgumentException(
                    "Operator LIKE is only supported for String fields, but '" + parameterName
                            + "' has type " + normalizedType.getSimpleName()
            );
        }

        this.parameterName = parameterName.trim();
        this.entityPath = entityPath.trim();
        this.fieldType = normalizedType;
        this.allowedOperators = Collections.unmodifiableSet(operatorsCopy);
    }

    public static FilterDefinition of(String field, Class<?> fieldType, FilterOperator... operators) {
        return of(field, field, fieldType, operators);
    }

    public static FilterDefinition of(String parameterName,
                                      String entityPath,
                                      Class<?> fieldType,
                                      FilterOperator... operators) {
        if (operators == null || operators.length == 0) {
            throw new IllegalArgumentException("operators must contain at least one operator");
        }
        EnumSet<FilterOperator> set = EnumSet.noneOf(FilterOperator.class);
        for (FilterOperator operator : operators) {
            Objects.requireNonNull(operator, "operator must not be null");
            set.add(operator);
        }
        return new FilterDefinition(parameterName, entityPath, fieldType, set);
    }

    public String getParameterName() {
        return parameterName;
    }

    public String getEntityPath() {
        return entityPath;
    }

    public Class<?> getFieldType() {
        return fieldType;
    }

    public Set<FilterOperator> getAllowedOperators() {
        return allowedOperators;
    }

    public boolean supports(FilterOperator operator) {
        return operator != null && allowedOperators.contains(operator);
    }
}
