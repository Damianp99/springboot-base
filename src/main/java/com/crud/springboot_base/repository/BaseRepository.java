package com.crud.springboot_base.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Generic JPA repository that keeps standard CRUD operations and adds
 * {@link JpaSpecificationExecutor} for dynamic filtering.
 *
 * <p>Existing repositories that extend {@link JpaRepository} continue to work
 * with {@code BaseServiceImpl}. Specification queries require a repository that
 * implements {@link JpaSpecificationExecutor}, which this interface provides.
 *
 * @param <E> entity type
 * @param <ID> identifier type
 */
@NoRepositoryBean
public interface BaseRepository<E, ID> extends JpaRepository<E, ID>, JpaSpecificationExecutor<E> {
}
