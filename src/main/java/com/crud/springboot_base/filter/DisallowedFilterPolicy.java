package com.crud.springboot_base.filter;

/**
 * Controls how {@link FilterSpecificationBuilder} handles query parameters that are
 * not declared in the allowlist or use a disallowed operator.
 */
public enum DisallowedFilterPolicy {

    /**
     * Fail-closed default: reject disallowed fields and operators with {@link InvalidFilterException}.
     */
    REJECT,

    /**
     * Silently ignore disallowed fields and operators while still validating values of allowed filters.
     */
    IGNORE
}
