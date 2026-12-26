package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.services.BaseService;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Generic single-DTO CRUD service that maps entities through {@link EntityMapper}
 * and exposes no-op lifecycle hooks for subclass customization.
 *
 * <p>The service depends only on {@link EntityMapper}, so any mapping library
 * can be used by passing an implementation of that interface, including
 * MapStruct or hand-written mappers.
 *
 * <p>For separated create, update, and response DTOs, extend
 * {@link BaseCrudServiceImpl}.
 *
 * @param <T> entity type
 * @param <DTO> DTO type
 * @param <ID> identifier type
 */
public abstract class BaseServiceImpl<T, DTO, ID>
        extends BaseCrudServiceImpl<T, DTO, DTO, DTO, ID>
        implements BaseService<DTO, ID> {

    protected final EntityMapper<T, DTO> entityMapper;

    /**
     * Creates the service with the {@link EntityMapper} used for every DTO conversion.
     *
     * @param repository JPA repository
     * @param entityMapper mapper used by CRUD operations
     * @param entityClass entity class
     * @param dtoClass DTO class
     */
    protected BaseServiceImpl(JpaRepository<T, ID> repository,
                              EntityMapper<T, DTO> entityMapper,
                              Class<T> entityClass,
                              Class<DTO> dtoClass) {
        super(repository, entityMapper, entityClass, dtoClass);
        this.entityMapper = entityMapper;
    }
}
