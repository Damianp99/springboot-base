package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.mapper.ModelMapperEntityMapper;
import com.crud.springboot_base.services.BaseService;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Generic single-DTO CRUD service that maps entities through {@link EntityMapper}
 * and exposes no-op lifecycle hooks for subclass customization.
 *
 * <p>Existing consumers can keep injecting {@link ModelMapper}. The legacy
 * constructor wraps that mapper in {@link ModelMapperEntityMapper}. New code
 * can inject an {@link EntityMapper} directly, including MapStruct mappers.
 * For separated create, update, and response DTOs, extend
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
     * Backward-compatible constructor that wraps {@link ModelMapper} in the
     * default {@link EntityMapper} adapter.
     *
     * @param repository JPA repository
     * @param mapper ModelMapper instance
     * @param entityClass entity class
     * @param dtoClass DTO class
     */
    protected BaseServiceImpl(JpaRepository<T, ID> repository,
                              ModelMapper mapper,
                              Class<T> entityClass,
                              Class<DTO> dtoClass) {
        this(repository, new ModelMapperEntityMapper<>(mapper, entityClass, dtoClass), entityClass, dtoClass);
    }

    /**
     * Constructor for MapStruct or other custom {@link EntityMapper} implementations.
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
