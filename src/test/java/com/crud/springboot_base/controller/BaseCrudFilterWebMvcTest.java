package com.crud.springboot_base.controller;

import com.crud.springboot_base.filter.FilterSpecificationBuilder;
import com.crud.springboot_base.services.BaseCrudService;
import com.crud.springboot_base.services.BaseService;
import com.crud.springboot_base.support.FilterableItem;
import com.crud.springboot_base.support.FilterableItem.Status;
import com.crud.springboot_base.support.FilterableItemDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.crud.springboot_base.filter.FilterOperator.BETWEEN;
import static com.crud.springboot_base.filter.FilterOperator.EQ;
import static com.crud.springboot_base.filter.FilterOperator.GTE;
import static com.crud.springboot_base.filter.FilterOperator.IN;
import static com.crud.springboot_base.filter.FilterOperator.LIKE;
import static com.crud.springboot_base.filter.FilterOperator.LTE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = BaseCrudFilterWebMvcTest.TestApp.class)
@AutoConfigureMockMvc
class BaseCrudFilterWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilteredCrudService filteredCrudService;

    @MockitoBean
    private UnfilteredCrudService unfilteredCrudService;

    @MockitoBean
    private SingleDtoFilteredService singleDtoFilteredService;

    @Test
    void unfilteredRequestWithPaginationDelegatesToFindAllPageable() throws Exception {
        FilterableItemDto item = new FilterableItemDto(1L, "Spring", new BigDecimal("20.00"), Status.ACTIVE);
        when(filteredCrudService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/filtered-items")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Spring"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(filteredCrudService).findAll(any(Pageable.class));
        verify(filteredCrudService, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void validFiltersDelegateToFindAllSpecificationPageable() throws Exception {
        FilterableItemDto item = new FilterableItemDto(2L, "Spring Guide", new BigDecimal("35.00"), Status.ACTIVE);
        when(filteredCrudService.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/filtered-items")
                        .param("name.like", "spring")
                        .param("price.gte", "10.00")
                        .param("price.lte", "50.00")
                        .param("status.in", "ACTIVE,DRAFT")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Spring Guide"));

        verify(filteredCrudService).findAll(any(Specification.class), any(Pageable.class));
        verify(filteredCrudService, never()).findAll(any(Pageable.class));
    }

    @Test
    void disallowedFieldReturns400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/filtered-items").param("secret", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.instance").value("/api/filtered-items"))
                .andExpect(jsonPath("$.errors.secret").exists());

        verify(filteredCrudService, never()).findAll(any(Pageable.class));
        verify(filteredCrudService, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void disallowedOperatorReturns400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/filtered-items").param("name.gte", "A"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors['name.gte']").exists());
    }

    @Test
    void invalidTypeValuesReturn400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/filtered-items").param("price.gte", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors['price.gte']").exists());

        mockMvc.perform(get("/api/filtered-items").param("releaseDate", "2026-99-99"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.releaseDate").exists());

        mockMvc.perform(get("/api/filtered-items").param("externalId", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.externalId").exists());

        mockMvc.perform(get("/api/filtered-items").param("status", "NO_SUCH_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.status").exists());
    }

    @Test
    void controllerWithoutFilterBuilderRemainsBackwardCompatible() throws Exception {
        FilterableItemDto item = new FilterableItemDto(3L, "Legacy", new BigDecimal("5.00"), Status.ACTIVE);
        when(unfilteredCrudService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/unfiltered-items").param("anything", "ignored"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Legacy"));

        verify(unfilteredCrudService).findAll(any(Pageable.class));
        verify(unfilteredCrudService, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void singleDtoBaseControllerInheritsFilterBuilderHook() throws Exception {
        FilterableItemDto item = new FilterableItemDto(4L, "SingleDto", new BigDecimal("12.00"), Status.ACTIVE);
        when(singleDtoFilteredService.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/single-dto-items").param("name.like", "single"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("SingleDto"));

        verify(singleDtoFilteredService).findAll(any(Specification.class), any(Pageable.class));
    }

    interface FilteredCrudService extends BaseCrudService<FilterableItemDto, FilterableItemDto, FilterableItemDto, Long> {
    }

    interface UnfilteredCrudService extends BaseCrudService<FilterableItemDto, FilterableItemDto, FilterableItemDto, Long> {
    }

    interface SingleDtoFilteredService extends BaseService<FilterableItemDto, Long> {
    }

    @SpringBootApplication
    static class TestApp {

        private static final FilterSpecificationBuilder<FilterableItem> FILTERS =
                FilterSpecificationBuilder.<FilterableItem>builder()
                        .allow("name", String.class, EQ, LIKE)
                        .allow("price", BigDecimal.class, GTE, LTE, BETWEEN)
                        .allow("releaseDate", LocalDate.class, EQ)
                        .allow("externalId", UUID.class, EQ)
                        .allow("status", Status.class, EQ, IN)
                        .build();

        @RestController
        @RequestMapping("/api/filtered-items")
        static class FilteredItemsController
                extends BaseCrudController<FilterableItemDto, FilterableItemDto, FilterableItemDto, Long> {

            FilteredItemsController(FilteredCrudService service) {
                super(service);
            }

            @Override
            protected FilterSpecificationBuilder<?> filterBuilder() {
                return FILTERS;
            }
        }

        @RestController
        @RequestMapping("/api/unfiltered-items")
        static class UnfilteredItemsController
                extends BaseCrudController<FilterableItemDto, FilterableItemDto, FilterableItemDto, Long> {

            UnfilteredItemsController(UnfilteredCrudService service) {
                super(service);
            }
        }

        @RestController
        @RequestMapping("/api/single-dto-items")
        static class SingleDtoFilteredController extends BaseController<FilterableItemDto, Long> {

            SingleDtoFilteredController(SingleDtoFilteredService service) {
                super(service);
            }

            @Override
            protected FilterSpecificationBuilder<?> filterBuilder() {
                return FILTERS;
            }
        }
    }
}
