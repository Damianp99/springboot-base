package com.crud.springboot_base.mapper;

import com.crud.springboot_base.controller.BaseCrudController;
import com.crud.springboot_base.services.impl.BaseCrudServiceImpl;
import com.crud.springboot_base.services.impl.BaseServiceImpl;
import com.crud.springboot_base.support.CatalogItem;
import com.crud.springboot_base.support.CatalogItemDto;
import com.crud.springboot_base.support.CatalogItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MapStructStyleCrudIntegrationTest {

    private final Map<Long, CatalogItem> store = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    private CatalogItemRepository repository;
    private CatalogItemMapStructStyleMapper mapper;
    private CatalogItemCrudService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        store.clear();
        sequence.set(0);
        repository = mock(CatalogItemRepository.class);
        when(repository.save(any(CatalogItem.class))).thenAnswer(invocation -> {
            CatalogItem item = invocation.getArgument(0);
            if (item.getId() == null) {
                item.setId(sequence.incrementAndGet());
            }
            store.put(item.getId(), item);
            return item;
        });
        when(repository.findById(any(Long.class))).thenAnswer(invocation ->
                Optional.ofNullable(store.get(invocation.getArgument(0))));
        when(repository.findAll(any(Pageable.class))).thenAnswer(invocation -> {
            Pageable pageable = invocation.getArgument(0);
            List<CatalogItem> items = new ArrayList<>(store.values());
            return new PageImpl<>(items, pageable, items.size());
        });

        mapper = new CatalogItemMapStructStyleMapper();
        service = new CatalogItemCrudService(repository, mapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new CatalogItemCrudController(service))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void wiresMapStructStyleMapperIntoCrudServiceWithoutModelMapper() {
        CatalogItemDto created = service.save(new CatalogItemDto(null, "Laptop", "electronics"));

        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getName()).isEqualTo("Laptop");
        assertThat(service.exposedModelMapper()).isNull();
        assertThat(service.exposedCrudMapper()).isSameAs(mapper);

        CatalogItemDto updated = service.update(1L, new CatalogItemDto(null, "Notebook", "computers"));
        assertThat(updated.getName()).isEqualTo("Notebook");
        assertThat(updated.getCategory()).isEqualTo("computers");

        CatalogItemDto patched = service.patch(1L, new CatalogItemDto(null, "Ultrabook", null));
        assertThat(patched.getName()).isEqualTo("Ultrabook");
        assertThat(patched.getCategory()).isEqualTo("computers");

        assertThat(service.findById(1L)).isPresent();
        assertThat(service.findAll(Pageable.ofSize(10)).getTotalElements()).isEqualTo(1);
    }

    @Test
    void wiresMapStructStyleMapperIntoSingleDtoService() {
        SingleDtoCatalogItemService singleDtoService = new SingleDtoCatalogItemService(repository, mapper);

        CatalogItemDto created = singleDtoService.save(new CatalogItemDto(null, "Phone", "electronics"));

        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getName()).isEqualTo("Phone");
        assertThat(singleDtoService.exposedEntityMapper()).isSameAs(mapper);
        assertThat(singleDtoService.exposedModelMapper()).isNull();
    }

    @Test
    void servesCrudEndpointsThroughControllerBackedByMapStructStyleMapper() throws Exception {
        mockMvc.perform(post("/api/catalog-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Laptop","category":"electronics"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.category").value("electronics"));

        mockMvc.perform(get("/api/catalog-items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"));

        mockMvc.perform(put("/api/catalog-items/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Notebook","category":"computers"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Notebook"))
                .andExpect(jsonPath("$.category").value("computers"));

        mockMvc.perform(patch("/api/catalog-items/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ultrabook"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ultrabook"))
                .andExpect(jsonPath("$.category").value("computers"));

        mockMvc.perform(get("/api/catalog-items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Ultrabook"));
    }

    /**
     * Hand-written mapper equivalent to a MapStruct mapper declared as
     * {@code @Mapper(componentModel = "spring")} and implementing {@link CrudEntityMapper}.
     * Mapping is explicit and does not use reflection or ModelMapper.
     */
    static class CatalogItemMapStructStyleMapper
            implements CrudEntityMapper<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto>,
            EntityMapper<CatalogItem, CatalogItemDto> {

        @Override
        public CatalogItemDto toDto(CatalogItem entity) {
            if (entity == null) {
                return null;
            }
            return new CatalogItemDto(entity.getId(), entity.getName(), entity.getCategory());
        }

        @Override
        public CatalogItem toEntity(CatalogItemDto dto) {
            if (dto == null) {
                return null;
            }
            CatalogItem entity = new CatalogItem(dto.getName(), dto.getCategory());
            entity.setId(dto.getId());
            return entity;
        }

        @Override
        public void updateEntity(CatalogItemDto dto, CatalogItem entity) {
            if (dto == null || entity == null) {
                return;
            }
            entity.setName(dto.getName());
            entity.setCategory(dto.getCategory());
        }
    }

    static class CatalogItemCrudService
            extends BaseCrudServiceImpl<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto, Long> {

        CatalogItemCrudService(CatalogItemRepository repository,
                               CrudEntityMapper<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto> mapper) {
            super(repository, mapper, CatalogItem.class, CatalogItemDto.class);
        }

        Object exposedModelMapper() {
            return mapper;
        }

        CrudEntityMapper<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto> exposedCrudMapper() {
            return crudMapper;
        }
    }

    static class SingleDtoCatalogItemService extends BaseServiceImpl<CatalogItem, CatalogItemDto, Long> {
        SingleDtoCatalogItemService(CatalogItemRepository repository, EntityMapper<CatalogItem, CatalogItemDto> mapper) {
            super(repository, mapper, CatalogItem.class, CatalogItemDto.class);
        }

        EntityMapper<CatalogItem, CatalogItemDto> exposedEntityMapper() {
            return entityMapper;
        }

        Object exposedModelMapper() {
            return mapper;
        }
    }

    @RestController
    @RequestMapping("/api/catalog-items")
    static class CatalogItemCrudController
            extends BaseCrudController<CatalogItemDto, CatalogItemDto, CatalogItemDto, Long> {

        CatalogItemCrudController(CatalogItemCrudService service) {
            super(service);
        }
    }
}
