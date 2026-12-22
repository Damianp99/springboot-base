package com.crud.springboot_base.support;

import org.springframework.data.auditing.DateTimeProvider;

import java.time.Instant;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;

/**
 * Controllable clock used to assert auditing timestamps without sleeping.
 */
public class MutableDateTimeProvider implements DateTimeProvider {

    private Instant current = Instant.parse("2026-01-01T00:00:00Z");

    public void setCurrent(Instant current) {
        this.current = current;
    }

    public Instant getCurrent() {
        return current;
    }

    @Override
    public Optional<TemporalAccessor> getNow() {
        return Optional.of(current);
    }
}
