package com.crud.springboot_base.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import java.time.Instant;

/**
 * Optional mapped superclass that adds soft deletion on top of
 * {@link BaseAuditableEntity}.
 *
 * <p>Entities opt in by extending this class. When such an entity is used with
 * {@code BaseCrudServiceImpl}, {@code deleteById} sets {@code deletedAt} and
 * {@code deletedBy} instead of removing the row, and the standard read, update,
 * and patch operations ignore rows whose {@code deletedAt} is not {@code null}.
 *
 * <p>Entities that extend only {@link BaseAuditableEntity}, or that do not extend
 * any base class, keep their current mapping and physical deletion behavior.
 */
@MappedSuperclass
public abstract class BaseSoftDeletableEntity extends BaseAuditableEntity implements SoftDeletable {

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by")
    private String deletedBy;

    /**
     * {@inheritDoc}
     */
    @Override
    public Instant getDeletedAt() {
        return deletedAt;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDeletedBy() {
        return deletedBy;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }
}
