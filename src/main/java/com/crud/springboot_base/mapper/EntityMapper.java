package com.crud.springboot_base.mapper;

/**
 * Maps between a persistence entity and a single API DTO.
 *
 * <p>The default runtime implementation is {@link ModelMapperEntityMapper}.
 * Consumers can supply MapStruct or hand-written mappers by implementing this
 * interface and injecting it into {@code BaseServiceImpl}.
 *
 * @param <E> entity type
 * @param <D> DTO type
 */
public interface EntityMapper<E, D> extends CrudEntityMapper<E, D, D, D> {
}
