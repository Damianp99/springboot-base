package com.crud.springboot_base.entity;

import java.time.Instant;

/**
 * Contract for entities that support opt-in soft deletion.
 *
 * <p>An entity that implements this interface (typically by extending
 * {@link BaseSoftDeletableEntity}) is never physically removed by
 * {@code BaseCrudServiceImpl#deleteById(Object)}. Instead the service records the
 * deletion timestamp and, when available, the auditor that requested the deletion.
 * Soft-deleted rows are excluded from the standard read and update operations.
 *
 * <p>Entities that do not implement this interface keep physical deletion.
 */
public interface SoftDeletable {

    /**
     * Returns the instant when the entity was soft-deleted.
     *
     * @return deletion timestamp, or {@code null} when the entity is active
     */
    Instant getDeletedAt();

    /**
     * Sets the soft deletion timestamp.
     *
     * @param deletedAt deletion timestamp, or {@code null} to mark the entity as active
     */
    void setDeletedAt(Instant deletedAt);

    /**
     * Returns the auditor that soft-deleted the entity.
     *
     * @return auditor identifier, or {@code null} when unknown or the entity is active
     */
    String getDeletedBy();

    /**
     * Sets the auditor that soft-deleted the entity.
     *
     * @param deletedBy auditor identifier, or {@code null}
     */
    void setDeletedBy(String deletedBy);

    /**
     * Returns whether the entity is currently soft-deleted.
     *
     * @return {@code true} when {@link #getDeletedAt()} is not {@code null}
     */
    default boolean isDeleted() {
        return getDeletedAt() != null;
    }
}
