package com.crud.springboot_base.support;

import com.crud.springboot_base.entity.BaseSoftDeletableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Rich soft-deletable test entity covering all types supported by FilterSpecificationBuilder.
 */
@Entity
@Table(name = "filterable_items")
public class FilterableItem extends BaseSoftDeletableEntity {

    public enum Status {
        DRAFT,
        ACTIVE,
        ARCHIVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Long quantity;
    private Integer priority;
    private BigDecimal price;
    private Double rating;
    private Boolean active;
    private Instant publishedAt;
    private LocalDate releaseDate;
    private UUID externalId;

    @Enumerated(EnumType.STRING)
    private Status status;

    protected FilterableItem() {
    }

    public FilterableItem(String name,
                          Long quantity,
                          Integer priority,
                          BigDecimal price,
                          Double rating,
                          Boolean active,
                          Instant publishedAt,
                          LocalDate releaseDate,
                          UUID externalId,
                          Status status) {
        this.name = name;
        this.quantity = quantity;
        this.priority = priority;
        this.price = price;
        this.rating = rating;
        this.active = active;
        this.publishedAt = publishedAt;
        this.releaseDate = releaseDate;
        this.externalId = externalId;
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

    public Long getQuantity() {
        return quantity;
    }

    public Integer getPriority() {
        return priority;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Double getRating() {
        return rating;
    }

    public Boolean getActive() {
        return active;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public UUID getExternalId() {
        return externalId;
    }

    public Status getStatus() {
        return status;
    }
}
