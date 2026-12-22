package com.crud.springboot_base.services;

/**
 * Generic single-DTO CRUD contract used by {@code BaseController} and service implementations.
 *
 * @param <DTO> DTO type
 * @param <ID> identifier type
 */
public interface BaseService<DTO, ID> extends BaseCrudService<DTO, DTO, DTO, ID> {
}
