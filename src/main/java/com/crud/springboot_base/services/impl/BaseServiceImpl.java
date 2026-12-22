package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.mapper.ModelMapperEntityMapper;
import com.crud.springboot_base.services.BaseService;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.Optional;

/**
 * Generic CRUD service that maps entities through {@link EntityMapper} and
 * exposes no-op lifecycle hooks for subclass customization.
 *
 * <p>Existing consumers can keep injecting {@link ModelMapper}. The legacy
 * constructor wraps that mapper in {@link ModelMapperEntityMapper}. New code
 * can inject an {@link EntityMapper} directly, including MapStruct mappers.
 *
 * <p>Specification queries delegate to {@link JpaSpecificationExecutor} and map
 * results through {@link EntityMapper}. Repositories that only extend
 * {@link JpaRepository} keep working for the original CRUD methods.
 *
 * @param <T> entity type
 * @param <DTO> DTO type
 * @param <ID> identifier type
 */
@Slf4j
public abstract class BaseServiceImpl<T, DTO, ID> implements BaseService<DTO, ID> {

    protected final JpaRepository<T, ID> repository;
    /**
     * Legacy ModelMapper reference. Set when this service is constructed with
     * {@link ModelMapper}. {@code null} when a custom {@link EntityMapper} is
     * supplied without an underlying ModelMapper.
     */
    protected final ModelMapper mapper;
    protected final EntityMapper<T, DTO> entityMapper;
    private final Class<T> entityClass;
    private final Class<DTO> dtoClass;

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
        this(repository, mapper, new ModelMapperEntityMapper<>(mapper, entityClass, dtoClass), entityClass, dtoClass);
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
        this(repository, resolveModelMapper(entityMapper), entityMapper, entityClass, dtoClass);
    }

    private BaseServiceImpl(JpaRepository<T, ID> repository,
                            ModelMapper mapper,
                            EntityMapper<T, DTO> entityMapper,
                            Class<T> entityClass,
                            Class<DTO> dtoClass) {
        this.repository = repository;
        this.mapper = mapper;
        this.entityMapper = entityMapper;
        this.entityClass = entityClass;
        this.dtoClass = dtoClass;
    }

    private static ModelMapper resolveModelMapper(EntityMapper<?, ?> entityMapper) {
        if (entityMapper instanceof ModelMapperEntityMapper<?, ?> modelMapperEntityMapper) {
            return modelMapperEntityMapper.getModelMapper();
        }
        return null;
    }

    @Override
    public Page<DTO> findAll(Pageable pageable) {
        log.info("Fetching page of {}", entityClass.getSimpleName());
        return repository.findAll(pageable).map(entityMapper::toDto);
    }

    @Override
    public Page<DTO> findAll(Specification<?> spec, Pageable pageable) {
        log.info("Fetching filtered page of {}", entityClass.getSimpleName());
        return specificationExecutor().findAll(typedSpecification(spec), pageable).map(entityMapper::toDto);
    }

    @Override
    public long count(Specification<?> spec) {
        return specificationExecutor().count(typedSpecification(spec));
    }

    @Override
    public Optional<DTO> findById(ID id) {
        return repository.findById(id).map(entityMapper::toDto);
    }

    @Override
    public DTO save(DTO dto) {
        T entity = entityMapper.toEntity(dto);
        beforeCreate(dto, entity);
        T savedEntity = repository.save(entity);
        afterCreate(savedEntity);
        return entityMapper.toDto(savedEntity);
    }

    @Override
    public DTO update(ID id, DTO dto) {
        T existingEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ID not found: " + id));

        beforeUpdate(id, dto, existingEntity);
        entityMapper.updateEntity(dto, existingEntity);
        enforceCanonicalId(existingEntity, id);

        T savedEntity = repository.save(existingEntity);
        afterUpdate(savedEntity);
        return entityMapper.toDto(savedEntity);
    }

    @Override
    public void deleteById(ID id) {
        T existingEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ID not found: " + id));
        beforeDelete(id, existingEntity);
        repository.deleteById(id);
        afterDelete(id);
    }

    /**
     * Invoked after DTO-to-entity mapping and before the new entity is persisted.
     * Default implementation is a no-op.
     *
     * @param dto incoming DTO
     * @param entity mapped entity about to be saved
     */
    protected void beforeCreate(DTO dto, T entity) {
        // no-op
    }

    /**
     * Invoked after a new entity has been persisted.
     * Default implementation is a no-op.
     *
     * @param savedEntity entity returned by the repository
     */
    protected void afterCreate(T savedEntity) {
        // no-op
    }

    /**
     * Invoked after the existing entity is loaded and before DTO values are applied.
     * Default implementation is a no-op.
     *
     * @param id canonical path identifier
     * @param dto incoming DTO
     * @param existingEntity currently persisted entity
     */
    protected void beforeUpdate(ID id, DTO dto, T existingEntity) {
        // no-op
    }

    /**
     * Invoked after an existing entity has been updated and persisted.
     * Default implementation is a no-op.
     *
     * @param savedEntity entity returned by the repository
     */
    protected void afterUpdate(T savedEntity) {
        // no-op
    }

    /**
     * Invoked after the existing entity is loaded and before it is deleted.
     * Default implementation is a no-op.
     *
     * @param id canonical path identifier
     * @param existingEntity currently persisted entity
     */
    protected void beforeDelete(ID id, T existingEntity) {
        // no-op
    }

    /**
     * Invoked after the entity has been deleted.
     * Default implementation is a no-op.
     *
     * @param id canonical path identifier
     */
    protected void afterDelete(ID id) {
        // no-op
    }

    /**
     * Resolves a specification executor from the injected repository.
     *
     * <p>{@code BaseRepository} implements {@link JpaSpecificationExecutor}.
     * Plain {@link JpaRepository} instances remain valid for CRUD methods that
     * do not use specifications.
     *
     * @return specification executor for the entity type
     */
    @SuppressWarnings("unchecked")
    private JpaSpecificationExecutor<T> specificationExecutor() {
        if (repository instanceof JpaSpecificationExecutor<?>) {
            return (JpaSpecificationExecutor<T>) repository;
        }
        throw new IllegalStateException(
                "Specification queries require a repository that implements JpaSpecificationExecutor. "
                        + "Extend BaseRepository or add JpaSpecificationExecutor to the repository interface.");
    }

    /**
     * Casts a service-level specification to the entity type of this implementation.
     *
     * @param spec specification supplied by the caller, may be {@code null}
     * @return specification typed to the entity
     */
    @SuppressWarnings("unchecked")
    private Specification<T> typedSpecification(Specification<?> spec) {
        return (Specification<T>) spec;
    }

    /**
     * Keeps path ID as source of truth even when DTO carries a different value.
     */
    private void enforceCanonicalId(T entity, ID id) {
        BeanWrapper wrapper = PropertyAccessorFactory.forBeanPropertyAccess(entity);
        if (wrapper.isWritableProperty("id")) {
            wrapper.setPropertyValue("id", id);
            return;
        }

        Field idField = ReflectionUtils.findField(entity.getClass(), "id");
        if (idField != null) {
            ReflectionUtils.makeAccessible(idField);
            ReflectionUtils.setField(idField, entity, id);
        }
    }
}
