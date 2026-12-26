package com.crud.springboot_base.filter;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.crud.springboot_base.filter.FilterOperator.BETWEEN;
import static com.crud.springboot_base.filter.FilterOperator.EQ;
import static com.crud.springboot_base.filter.FilterOperator.GT;
import static com.crud.springboot_base.filter.FilterOperator.GTE;
import static com.crud.springboot_base.filter.FilterOperator.IN;
import static com.crud.springboot_base.filter.FilterOperator.LIKE;
import static com.crud.springboot_base.filter.FilterOperator.LTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilterSpecificationBuilderTest {

    @Test
    void resolvesFilterOperatorFromSuffixCaseInsensitively() {
        assertThat(FilterOperator.fromSuffix("eq")).contains(EQ);
        assertThat(FilterOperator.fromSuffix("GTE")).contains(GTE);
        assertThat(FilterOperator.fromSuffix("between")).contains(BETWEEN);
        assertThat(FilterOperator.fromSuffix("unknown")).isEmpty();
        assertThat(FilterOperator.fromSuffix(" ")).isEmpty();
        assertThat(FilterOperator.fromSuffix(null)).isEmpty();
    }

    @Test
    void validatesFilterDefinitionConstraints() {
        assertThatThrownBy(() -> FilterDefinition.of(" ", String.class, EQ))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FilterDefinition.of("name", " ", String.class, EQ))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FilterDefinition.of("items", List.class, EQ))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FilterDefinition.of("name", String.class))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FilterDefinition("name", "name", String.class, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FilterDefinition.of("price", BigDecimal.class, LIKE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LIKE");
    }

    @Test
    void emptyAllowlistIsFailClosedAndIgnoresPaginationParams() {
        FilterSpecificationBuilder<Object> builder = FilterSpecificationBuilder.builder().build();

        assertThat(builder.getDisallowedFilterPolicy()).isEqualTo(DisallowedFilterPolicy.REJECT);
        assertThat(builder.getIgnoredParameters()).containsExactlyInAnyOrder("page", "size", "sort");
        assertThat(builder.build(null)).isNull();
        assertThat(builder.build(Map.of())).isNull();
        assertThat(builder.buildFromSingleValues(Map.of("page", "0", "size", "20", "sort", "id,desc"))).isNull();

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of("name", "alice")))
                .isInstanceOf(InvalidFilterException.class)
                .satisfies(ex -> {
                    InvalidFilterException ife = (InvalidFilterException) ex;
                    assertThat(ife.getParameter()).isEqualTo("name");
                    assertThat(ife.getReason()).contains("not allowed");
                });
    }

    @Test
    void rejectsDisallowedOperatorAndUnknownOperatorSuffix() {
        FilterSpecificationBuilder<Object> builder = FilterSpecificationBuilder.builder()
                .allow("name", String.class, EQ, LIKE)
                .allow("price", BigDecimal.class, GTE, LTE, BETWEEN)
                .build();

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of("name.gt", "A")))
                .isInstanceOf(InvalidFilterException.class)
                .satisfies(ex -> {
                    InvalidFilterException ife = (InvalidFilterException) ex;
                    assertThat(ife.getParameter()).isEqualTo("name.gt");
                    assertThat(ife.getReason()).contains("not allowed");
                });

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of("name.regex", ".*")))
                .isInstanceOf(InvalidFilterException.class)
                .satisfies(ex -> {
                    InvalidFilterException ife = (InvalidFilterException) ex;
                    assertThat(ife.getParameter()).isEqualTo("name.regex");
                    assertThat(ife.getReason()).contains("Unsupported operator");
                });
    }

    @Test
    void ignorePolicySkipsDisallowedFieldsAndOperatorsButStillValidatesAllowedValues() {
        FilterSpecificationBuilder<Object> builder = FilterSpecificationBuilder.builder()
                .allow("price", BigDecimal.class, GTE)
                .ignoreParameters("locale")
                .onDisallowed(DisallowedFilterPolicy.IGNORE)
                .build();

        assertThat(builder.buildFromSingleValues(Map.of(
                "secret", "abc",
                "price.lt", "10",
                "price.regex", ".*",
                "locale", "it"
        ))).isNull();

        assertThat(builder.buildFromSingleValues(Map.of(
                "secret", "abc",
                "price.gte", "15.50"
        ))).isNotNull();

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of(
                "secret", "abc",
                "price.gte", "invalid"
        ))).isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void validatesInAndBetweenArityAndMissingValues() {
        FilterSpecificationBuilder<Object> builder = FilterSpecificationBuilder.builder()
                .allow("name", String.class, EQ, IN)
                .allow("price", BigDecimal.class, BETWEEN, GT)
                .build();

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of("name.in", " , ")))
                .isInstanceOf(InvalidFilterException.class);

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of("price.between", "10")))
                .isInstanceOf(InvalidFilterException.class);

        assertThatThrownBy(() -> builder.buildFromSingleValues(Map.of("price.between", "10,20,30")))
                .isInstanceOf(InvalidFilterException.class);

        Map<String, String[]> emptyValues = new LinkedHashMap<>();
        emptyValues.put("price.gt", new String[0]);
        assertThatThrownBy(() -> builder.build(emptyValues))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void supportsMultiValueMapAndAliasedEntityPath() {
        FilterSpecificationBuilder<Object> builder = FilterSpecificationBuilder.builder()
                .allow("categoryCode", "category.code", String.class, EQ, IN)
                .build();

        assertThat(builder.getAllowedFilters().get("categoryCode").getEntityPath()).isEqualTo("category.code");
        assertThat(builder.buildFromMultiValueMap(null)).isNull();

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("categoryCode.in", "BOOKS");
        params.add("categoryCode.in", "TECH");
        params.add("page", "0");

        Specification<Object> spec = builder.buildFromMultiValueMap(params);
        assertThat(spec).isNotNull();
    }
}
