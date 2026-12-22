package com.crud.springboot_base.controller;

import com.crud.springboot_base.services.BaseService;

/**
 * Generic single-DTO REST CRUD controller.
 *
 * <p>For separated create, update, and response DTOs, extend
 * {@link BaseCrudController}.
 *
 * @param <DTO> DTO type
 * @param <ID> identifier type
 */
public abstract class BaseController<DTO, ID> extends BaseCrudController<DTO, DTO, DTO, ID> {

    protected final BaseService<DTO, ID> service;

    protected BaseController(BaseService<DTO, ID> service) {
        super(service);
        this.service = service;
    }
}
