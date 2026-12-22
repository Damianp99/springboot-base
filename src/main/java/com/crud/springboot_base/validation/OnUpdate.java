package com.crud.springboot_base.validation;

import jakarta.validation.groups.Default;

/**
 * Bean Validation group applied on full resource updates ({@code PUT}).
 *
 * <p>Extends {@link Default} so ungrouped constraints continue to run alongside
 * update-specific constraints.
 */
public interface OnUpdate extends Default {
}
