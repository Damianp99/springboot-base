package com.crud.springboot_base.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Optional mapped superclass that adds auditing timestamps and optimistic locking.
 *
 * <p>Entities opt in by extending this class. Entities that do not extend it keep
 * their current mapping and persistence behavior.
 *
 * <p>Auditing timestamps are populated only when the consumer enables Spring Data
 * JPA auditing, for example with {@code @EnableJpaAuditing} or by setting
 * {@code springboot-base.jpa.auditing.enabled=true}. This library does not enable
 * auditing by default, so slice tests such as {@code @WebMvcTest} stay unaffected.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseAuditableEntity {

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    /**
     * Returns the instant when the entity was first persisted.
     *
     * @return creation timestamp, or {@code null} before the first persist
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets the creation timestamp. Intended for JPA auditing and tests.
     *
     * @param createdAt creation timestamp
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Returns the instant when the entity was last persisted.
     *
     * @return last modification timestamp, or {@code null} before the first persist
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Sets the last modification timestamp. Intended for JPA auditing and tests.
     *
     * @param updatedAt last modification timestamp
     */
    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Returns the optimistic locking version.
     *
     * @return current version, or {@code null} before the first persist
     */
    public Long getVersion() {
        return version;
    }

    /**
     * Sets the optimistic locking version. Intended for JPA and tests.
     *
     * @param version entity version
     */
    public void setVersion(Long version) {
        this.version = version;
    }
}
