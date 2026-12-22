package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.CrudEntityMapper;
import com.crud.springboot_base.mapper.ModelMapperCrudEntityMapper;
import com.crud.springboot_base.services.BaseCrudService;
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
 * Generic CRUD service supporting separated create, update, and response DTO types,
 * mapping through {@link CrudEntityMapper}, partial updates via {@link #patch},
 * and no-op lifecycle hooks for subclass customization.
 *
 * @param <T> entity type
 * @param <CREATE_DTO> DTO accepted on creation
 * @param <UPDATE_DTO> DTO accepted on full updates and partial patches
 * @param <RESPONSE_DTO> DTO returned by read and write operations
 * @param <ID> identifier type
 */
@Slf4j
public abstract class BaseCrudServiceImpl<T, CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID>
        implements BaseCrudService<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID> {

    protected final JpaRepository<T, ID> repository;

    /**
     * ModelMapper reference when constructed with {@link ModelMapper} or a
     * {@link ModelMapperCrudEntityMapper}; {@code null} when a custom mapper
     * is supplied without an underlying ModelMapper.
     */
    protected final ModelMapper mapper;
    protected final CrudEntityMapper<T, CREATE_DTO, UPDATE_DTO, RESPONSE_DTO> crudMapper;
    private final Class<T> entityClass;

    protected BaseCrudServiceImpl(JpaRepository<T, ID> repository,
                                  ModelMapper mapper,
                                  Class<T> entityClass,
                                  Class<RESPONSE_DTO> responseDtoClass) {
        this(repository,
                mapper,
                new ModelMapperCrudEntityMapper<>(mapper, entityClass, responseDtoClass),
                entityClass);
    }

    protected BaseCrudServiceImpl(JpaRepository<T, ID> repository,
                                  CrudEntityMapper<T, CREATE_DTO, UPDATE_DTO, RESPONSE_DTO> crudMapper,
                                  Class<T> entityClass,
                                  Class<RESPONSE_DTO> responseDtoClass) {
        this(repository, resolveModelMapper(crudMapper), crudMapper, entityClass);
    }

    private BaseCrudServiceImpl(JpaRepository<T, ID> repository,
                                ModelMapper mapper,
                                CrudEntityMapper<T, CREATE_DTO, UPDATE_DTO, RESPONSE_DTO> crudMapper,
                                Class<T> entityClass) {
        this.repository = repository;
        this.mapper = mapper;
        this.crudMapper = crudMapper;
        this.entityClass = entityClass;
    }

    private static ModelMapper resolveModelMapper(CrudEntityMapper<?, ?, ?, ?> crudMapper) {
        if (crudMapper instanceof ModelMapperCrudEntityMapper<?, ?, ?, ?> modelMapperAdapter) {
            return modelMapperAdapter.getModelMapper();
        }
        return null;
    }

    @Override
    public Page<RESPONSE_DTO> findAll(Pageable pageable) {
        log.info("Fetching page of {}", entityClass.getSimpleName());
        return repository.findAll(pageable).map(crudMapper::toDto);
    }

    @Override
    public Page<RESPONSE_DTO> findAll(Specification<?> spec, Pageable pageable) {
        log.info("Fetching filtered page of {}", entityClass.getSimpleName());
        return specificationExecutor().findAll(typedSpecification(spec), pageable).map(crudMapper::toDto);
    }

    @Override
    public long count(Specification<?> spec) {
        return specificationExecutor().count(typedSpecification(spec));
    }

    @Override
    public Optional<RESPONSE_DTO> findById(ID id) {
        return repository.findById(id).map(crudMapper::toDto);
    }

    @Override
    public RESPONSE_DTO save(CREATE_DTO dto) {
        T entity = crudMapper.toEntity(dto);
        beforeCreate(dto, entity);
        T savedEntity = repository.save(entity);
        afterCreate(savedEntity);
        return crudMapper.toDto(savedEntity);
    }

    @Override
    public RESPONSE_DTO update(ID id, UPDATE_DTO dto) {
        T existingEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ID not found: " + id));

        beforeUpdate(id, dto, existingEntity);
        crudMapper.updateEntity(dto, existingEntity);
        enforceCanonicalId(existingEntity, id);

        T savedEntity = repository.save(existingEntity);
        afterUpdate(savedEntity);
        return crudMapper.toDto(savedEntity);
    }

    @Override
    public RESPONSE_DTO patch(ID id, UPDATE_DTO dto) {
        T existingEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ID not found: " + id));

        beforePatch(id, dto, existingEntity);
        crudMapper.patchEntity(dto, existingEntity);
        enforceCanonicalId(existingEntity, id);

        T savedEntity = repository.save(existingEntity);
        afterPatch(savedEntity);
        return crudMapper.toDto(savedEntity);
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
     * @param dto incoming create DTO
     * @param entity mapped entity about to be saved
     */
    protected void beforeCreate(CREATE_DTO dto, T entity) {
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
     * Invoked after the existing entity is loaded and before full update values are applied.
     * Default implementation is a no-op.
     *
     * @param id canonical path identifier
     * @param dto incoming update DTO
     * @param existingEntity currently persisted entity
     */
    protected void beforeUpdate(ID id, UPDATE_DTO dto, T existingEntity) {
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
     * Invoked after the existing entity is loaded and before partial patch values are applied.
     * Default implementation is a no-op.
     *
     * @param id canonical path identifier
     * @param dto incoming patch DTO
     * @param existingEntity currently persisted entity
     */
    protected void beforePatch(ID id, UPDATE_DTO dto, T existingEntity) {
        // no-op
    }

    /**
     * Invoked after an existing entity has been patched and persisted.
     * Default implementation is a no-op.
     *
     * @param savedEntity entity returned by the repository
     */
    protected void afterPatch(T savedEntity) {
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

    @SuppressWarnings("unchecked")
    private JpaSpecificationExecutor<T> specificationExecutor() {
        if (repository instanceof JpaSpecificationExecutor<?>) {
            return (JpaSpecificationExecutor<T>) repository;
        }
        throw new IllegalStateException(
                "Specification queries require a repository that implements JpaSpecificationExecutor. "
                        + "Extend BaseRepository or add JpaSpecificationExecutor to the repository interface.");
    }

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
