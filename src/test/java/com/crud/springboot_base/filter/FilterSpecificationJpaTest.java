package com.crud.springboot_base.filter;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.services.impl.BaseServiceImpl;
import com.crud.springboot_base.support.FilterableItem;
import com.crud.springboot_base.support.FilterableItem.Status;
import com.crud.springboot_base.support.FilterableItemDto;
import com.crud.springboot_base.support.FilterableItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static com.crud.springboot_base.filter.FilterOperator.BETWEEN;
import static com.crud.springboot_base.filter.FilterOperator.EQ;
import static com.crud.springboot_base.filter.FilterOperator.GT;
import static com.crud.springboot_base.filter.FilterOperator.GTE;
import static com.crud.springboot_base.filter.FilterOperator.IN;
import static com.crud.springboot_base.filter.FilterOperator.LIKE;
import static com.crud.springboot_base.filter.FilterOperator.LT;
import static com.crud.springboot_base.filter.FilterOperator.LTE;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class FilterSpecificationJpaTest {

    private static final UUID UUID_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID UUID_BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID UUID_GAMMA = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID UUID_DELTA = UUID.fromString("44444444-4444-4444-4444-444444444444");

    private static final PageRequest ALL_BY_NAME = PageRequest.of(0, 20, Sort.by("name").ascending());

    private static final FilterSpecificationBuilder<FilterableItem> FILTER_BUILDER =
            FilterSpecificationBuilder.<FilterableItem>builder()
                    .allow("name", String.class, EQ, LIKE, IN)
                    .allow("quantity", Long.class, EQ, GT, GTE, LT, LTE, BETWEEN)
                    .allow("priority", Integer.class, EQ, GT, GTE, LT, LTE, IN)
                    .allow("price", BigDecimal.class, EQ, GT, GTE, LT, LTE, BETWEEN)
                    .allow("rating", Double.class, EQ, GT, GTE, LT, LTE, BETWEEN)
                    .allow("active", Boolean.class, EQ)
                    .allow("publishedAt", Instant.class, EQ, GT, GTE, LT, LTE, BETWEEN)
                    .allow("releaseDate", LocalDate.class, EQ, GT, GTE, LT, LTE, BETWEEN)
                    .allow("externalId", UUID.class, EQ, IN)
                    .allow("status", Status.class, EQ, IN)
                    .build();

    @Autowired
    private FilterableItemRepository repository;

    private FilterableItemService service;
    private Long alphaId;
    private Long deltaId;

    @BeforeEach
    void setUp() {
        alphaId = repository.save(new FilterableItem(
                "Alpha 100% Kit",
                10L,
                1,
                new BigDecimal("19.99"),
                4.2,
                true,
                Instant.parse("2026-01-10T10:00:00Z"),
                LocalDate.of(2026, 1, 10),
                UUID_ALPHA,
                Status.ACTIVE
        )).getId();

        repository.save(new FilterableItem(
                "Beta_Pro",
                50L,
                2,
                new BigDecimal("49.50"),
                4.8,
                true,
                Instant.parse("2026-03-15T12:00:00Z"),
                LocalDate.of(2026, 3, 15),
                UUID_BETA,
                Status.ACTIVE
        ));

        repository.save(new FilterableItem(
                "Gamma Basic",
                100L,
                3,
                new BigDecimal("99.00"),
                3.5,
                false,
                Instant.parse("2026-06-20T18:30:00Z"),
                LocalDate.of(2026, 6, 20),
                UUID_GAMMA,
                Status.DRAFT
        ));

        deltaId = repository.save(new FilterableItem(
                "Delta Hidden",
                25L,
                2,
                new BigDecimal("30.00"),
                4.9,
                true,
                Instant.parse("2026-02-01T08:00:00Z"),
                LocalDate.of(2026, 2, 1),
                UUID_DELTA,
                Status.ACTIVE
        )).getId();

        repository.flush();
        service = new FilterableItemService(repository);
        service.deleteById(deltaId);
    }

    @Test
    void supportsEqLikeAndEscapesWildcards() {
        Specification<FilterableItem> eqSpec = FILTER_BUILDER.buildFromSingleValues(Map.of("name", "Beta_Pro"));
        assertThat(service.findAll(eqSpec, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Beta_Pro");

        Specification<FilterableItem> likeSpec = FILTER_BUILDER.buildFromSingleValues(Map.of("name.like", "alpha"));
        assertThat(service.findAll(likeSpec, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit");

        Specification<FilterableItem> literalPercent = FILTER_BUILDER.buildFromSingleValues(Map.of("name.like", "100%"));
        assertThat(service.findAll(literalPercent, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit");

        Specification<FilterableItem> literalUnderscore = FILTER_BUILDER.buildFromSingleValues(Map.of("name.like", "beta_"));
        assertThat(service.findAll(literalUnderscore, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Beta_Pro");
    }

    @Test
    void supportsNumericComparisonOperatorsAndBetween() {
        Specification<FilterableItem> gtAndLt = FILTER_BUILDER.buildFromSingleValues(Map.of(
                "quantity.gt", "10",
                "quantity.lt", "100"
        ));
        assertThat(service.findAll(gtAndLt, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Beta_Pro");

        Specification<FilterableItem> gteAndLte = FILTER_BUILDER.buildFromSingleValues(Map.of(
                "price.gte", "19.99",
                "price.lte", "49.50"
        ));
        assertThat(service.findAll(gteAndLte, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit", "Beta_Pro");

        Specification<FilterableItem> between = FILTER_BUILDER.buildFromSingleValues(Map.of(
                "rating.between", "4.0,5.0"
        ));
        assertThat(service.findAll(between, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit", "Beta_Pro");

        Specification<FilterableItem> repeatedBetween = FILTER_BUILDER.build(Map.of(
                "quantity.between", new String[]{"10", "50"}
        ));
        assertThat(service.findAll(repeatedBetween, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit", "Beta_Pro");
    }

    @Test
    void supportsBooleanInstantLocalDateUuidEnumAndIn() {
        assertThat(service.findAll(FILTER_BUILDER.buildFromSingleValues(Map.of("active", "false")), ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Gamma Basic");

        assertThat(service.findAll(
                FILTER_BUILDER.buildFromSingleValues(Map.of("publishedAt.gte", "2026-03-01T00:00:00Z")),
                ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Beta_Pro", "Gamma Basic");

        assertThat(service.findAll(
                FILTER_BUILDER.buildFromSingleValues(Map.of("releaseDate.between", "2026-01-01,2026-03-31")),
                ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit", "Beta_Pro");

        assertThat(service.findAll(
                FILTER_BUILDER.buildFromSingleValues(Map.of("externalId", UUID_ALPHA.toString())),
                ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit");

        assertThat(service.findAll(
                FILTER_BUILDER.buildFromSingleValues(Map.of("status", "draft")),
                ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Gamma Basic");

        assertThat(service.findAll(
                FILTER_BUILDER.buildFromSingleValues(Map.of("priority.in", "1,3")),
                ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit", "Gamma Basic");
    }

    @Test
    void combinesDynamicFiltersWithPageableAndNeverExposesSoftDeletedRows() {
        // Delta Hidden is ACTIVE, price 30.00, externalId = UUID_DELTA, but soft-deleted.
        Specification<FilterableItem> activeSpec = FILTER_BUILDER.buildFromSingleValues(Map.of(
                "status.in", "ACTIVE,DRAFT",
                "active", "true"
        ));
        Page<FilterableItemDto> page0 = service.findAll(activeSpec, PageRequest.of(0, 1, Sort.by("name").ascending()));
        assertThat(page0.getTotalElements()).isEqualTo(2);
        assertThat(page0.getContent()).extracting(FilterableItemDto::getName).containsExactly("Alpha 100% Kit");

        Page<FilterableItemDto> page1 = service.findAll(activeSpec, PageRequest.of(1, 1, Sort.by("name").ascending()));
        assertThat(page1.getContent()).extracting(FilterableItemDto::getName).containsExactly("Beta_Pro");

        // Direct filter targeting the soft-deleted row's exact UUID must still return empty.
        Specification<FilterableItem> deletedUuidSpec = FILTER_BUILDER.buildFromSingleValues(Map.of(
                "externalId", UUID_DELTA.toString()
        ));
        assertThat(service.findAll(deletedUuidSpec, ALL_BY_NAME)).isEmpty();
        assertThat(service.count(deletedUuidSpec)).isZero();

        // Null spec must also exclude soft-deleted rows.
        assertThat(service.findAll((Specification<?>) null, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Alpha 100% Kit", "Beta_Pro", "Gamma Basic");

        // After restore, the same dynamic filter finds Delta Hidden again.
        service.restore(deltaId);
        assertThat(service.findAll(deletedUuidSpec, ALL_BY_NAME))
                .extracting(FilterableItemDto::getName)
                .containsExactly("Delta Hidden");
        assertThat(alphaId).isNotNull();
    }

    static class FilterableItemService extends BaseServiceImpl<FilterableItem, FilterableItemDto, Long> {
        FilterableItemService(FilterableItemRepository repository) {
            super(repository, new FilterableItemMapper(), FilterableItem.class, FilterableItemDto.class);
        }
    }

    static class FilterableItemMapper implements EntityMapper<FilterableItem, FilterableItemDto> {
        @Override
        public FilterableItemDto toDto(FilterableItem entity) {
            return new FilterableItemDto(entity.getId(), entity.getName(), entity.getPrice(), entity.getStatus());
        }

        @Override
        public FilterableItem toEntity(FilterableItemDto dto) {
            return new FilterableItem(
                    dto.getName(), 0L, 0, dto.getPrice(), 0.0, true,
                    Instant.EPOCH, LocalDate.EPOCH, UUID.randomUUID(), dto.getStatus()
            );
        }

        @Override
        public void updateEntity(FilterableItemDto dto, FilterableItem entity) {
            entity.setName(dto.getName());
        }
    }
}
