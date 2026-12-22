package com.crud.springboot_base.validation;

import jakarta.validation.groups.Default;

/**
 * Bean Validation group applied on resource creation ({@code POST}).
 *
 * <p>Extends {@link Default} so ungrouped constraints continue to run alongside
 * create-specific constraints.
 */
public interface OnCreate extends Default {
}
