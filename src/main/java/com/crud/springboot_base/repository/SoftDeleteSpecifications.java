package com.crud.springboot_base.repository;

import com.crud.springboot_base.entity.SoftDeletable;
import org.springframework.data.jpa.domain.Specification;

/**
 * Reusable {@link Specification} helpers for entities that implement {@link SoftDeletable}.
 *
 * <p>{@code BaseCrudServiceImpl} applies {@link #notDeleted()} automatically to its
 * standard queries when the entity type is soft-deletable. Consumers can reuse these
 * helpers in custom repository or service queries, for example to list rows that are
 * in the soft-deleted state.
 */
public final class SoftDeleteSpecifications {

    /**
     * Entity attribute that stores the soft deletion timestamp.
     */
    public static final String DELETED_AT = "deletedAt";

    private SoftDeleteSpecifications() {
        // utility class
    }

    /**
     * Matches entities that are not soft-deleted ({@code deletedAt IS NULL}).
     *
     * @param <E> entity type exposing the {@code deletedAt} attribute
     * @return specification that keeps only active rows
     */
    public static <E> Specification<E> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get(DELETED_AT));
    }

    /**
     * Matches entities that are soft-deleted ({@code deletedAt IS NOT NULL}).
     *
     * @param <E> entity type exposing the {@code deletedAt} attribute
     * @return specification that keeps only soft-deleted rows
     */
    public static <E> Specification<E> onlyDeleted() {
        return (root, query, cb) -> cb.isNotNull(root.get(DELETED_AT));
    }
}
