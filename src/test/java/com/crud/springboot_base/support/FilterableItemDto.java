package com.crud.springboot_base.support;

import java.math.BigDecimal;

public class FilterableItemDto {

    private Long id;
    private String name;
    private BigDecimal price;
    private FilterableItem.Status status;

    public FilterableItemDto() {
    }

    public FilterableItemDto(Long id, String name, BigDecimal price, FilterableItem.Status status) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public FilterableItem.Status getStatus() {
        return status;
    }

    public void setStatus(FilterableItem.Status status) {
        this.status = status;
    }
}
