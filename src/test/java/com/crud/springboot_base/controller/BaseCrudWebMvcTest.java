package com.crud.springboot_base.controller;

import com.crud.springboot_base.services.BaseCrudService;
import com.crud.springboot_base.services.BaseService;
import com.crud.springboot_base.validation.OnCreate;
import com.crud.springboot_base.validation.OnUpdate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BaseCrudWebMvcTest {

    @Mock
    private BaseService<SingleItemDto, Long> singleService;

    @Mock
    private BaseCrudService<CreateProductDto, UpdateProductDto, ProductResponseDto, Long> separatedService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new SingleItemController(singleService),
                        new SeparatedProductController(separatedService)
                )
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setValidator(validator)
                .build();
    }

    @Nested
    @DisplayName("Validation groups OnCreate and OnUpdate on single-DTO BaseController")
    class SingleDtoValidationAndPatch {

        @Test
        void postValidatesDefaultAndOnCreateWithoutRequiringOnUpdateFields() throws Exception {
            when(singleService.save(any(SingleItemDto.class)))
                    .thenReturn(new SingleItemDto(1L, "Widget", "SKU-1", null));

            mockMvc.perform(post("/api/items")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Widget","sku":"SKU-1"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.name").value("Widget"))
                    .andExpect(jsonPath("$.sku").value("SKU-1"));
        }

        @Test
        void postRejectsMissingOnCreateField() throws Exception {
            mockMvc.perform(post("/api/items")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Widget"}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void postRejectsMissingDefaultGroupField() throws Exception {
            mockMvc.perform(post("/api/items")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"sku":"SKU-1"}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void putValidatesDefaultAndOnUpdateWithoutRequiringOnCreateFields() throws Exception {
            when(singleService.update(eq(1L), any(SingleItemDto.class)))
                    .thenReturn(new SingleItemDto(1L, "Widget v2", "SKU-1", "price adjustment"));

            mockMvc.perform(put("/api/items/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Widget v2","updateReason":"price adjustment"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Widget v2"))
                    .andExpect(jsonPath("$.updateReason").value("price adjustment"));
        }

        @Test
        void putRejectsMissingOnUpdateField() throws Exception {
            mockMvc.perform(put("/api/items/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Widget v2"}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void patchAcceptsPartialPayloadWithoutTriggeringFullDtoConstraints() throws Exception {
            when(singleService.patch(eq(1L), any(SingleItemDto.class)))
                    .thenReturn(new SingleItemDto(1L, "Patched Name", "SKU-1", null));

            mockMvc.perform(patch("/api/items/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Patched Name"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.name").value("Patched Name"))
                    .andExpect(jsonPath("$.sku").value("SKU-1"));
        }
    }

    @Nested
    @DisplayName("Separated DTOs on BaseCrudController")
    class SeparatedDtoControllerTests {

        @Test
        void supportsFullCrudAndPatchWithSeparatedDtos() throws Exception {
            ProductResponseDto created = new ProductResponseDto(10L, "Keyboard", "Mechanical");
            ProductResponseDto updated = new ProductResponseDto(10L, "Keyboard Pro", "Wireless");
            ProductResponseDto patched = new ProductResponseDto(10L, "Keyboard Pro", "Silent");

            when(separatedService.save(any(CreateProductDto.class))).thenReturn(created);
            when(separatedService.findById(10L)).thenReturn(Optional.of(created));
            when(separatedService.findById(99L)).thenReturn(Optional.empty());
            when(separatedService.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(created), PageRequest.of(0, 5), 1));
            when(separatedService.update(eq(10L), any(UpdateProductDto.class))).thenReturn(updated);
            when(separatedService.patch(eq(10L), any(UpdateProductDto.class))).thenReturn(patched);

            mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Keyboard","description":"Mechanical"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(10))
                    .andExpect(jsonPath("$.name").value("Keyboard"));

            mockMvc.perform(get("/api/products/10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.description").value("Mechanical"));

            mockMvc.perform(get("/api/products/99"))
                    .andExpect(status().isNotFound());

            mockMvc.perform(get("/api/products?page=0&size=5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(10));

            mockMvc.perform(put("/api/products/10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Keyboard Pro","description":"Wireless"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Keyboard Pro"));

            mockMvc.perform(patch("/api/products/10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"description":"Silent"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.description").value("Silent"));

            mockMvc.perform(delete("/api/products/10"))
                    .andExpect(status().isNoContent());
            verify(separatedService).deleteById(10L);
        }

        @Test
        void validatesSeparatedCreateAndUpdateDtosWithGroups() throws Exception {
            mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"description":"Missing required name"}
                                    """))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(put("/api/products/10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"description":"Missing required name on PUT"}
                                    """))
                    .andExpect(status().isBadRequest());
        }
    }

    @RestController
    @RequestMapping("/api/items")
    private static class SingleItemController extends BaseController<SingleItemDto, Long> {
        private SingleItemController(BaseService<SingleItemDto, Long> service) {
            super(service);
        }
    }

    @RestController
    @RequestMapping("/api/products")
    private static class SeparatedProductController
            extends BaseCrudController<CreateProductDto, UpdateProductDto, ProductResponseDto, Long> {
        private SeparatedProductController(
                BaseCrudService<CreateProductDto, UpdateProductDto, ProductResponseDto, Long> service) {
            super(service);
        }
    }

    public static class SingleItemDto {
        private Long id;

        @NotBlank
        private String name;

        @NotBlank(groups = OnCreate.class)
        private String sku;

        @NotNull(groups = OnUpdate.class)
        private String updateReason;

        public SingleItemDto() {
        }

        public SingleItemDto(Long id, String name, String sku, String updateReason) {
            this.id = id;
            this.name = name;
            this.sku = sku;
            this.updateReason = updateReason;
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

        public String getSku() {
            return sku;
        }

        public void setSku(String sku) {
            this.sku = sku;
        }

        public String getUpdateReason() {
            return updateReason;
        }

        public void setUpdateReason(String updateReason) {
            this.updateReason = updateReason;
        }
    }

    public static class CreateProductDto {
        @NotBlank(groups = OnCreate.class)
        private String name;
        private String description;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }

    public static class UpdateProductDto {
        @NotBlank(groups = OnUpdate.class)
        private String name;
        private String description;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }

    public static class ProductResponseDto {
        private Long id;
        private String name;
        private String description;

        public ProductResponseDto() {
        }

        public ProductResponseDto(Long id, String name, String description) {
            this.id = id;
            this.name = name;
            this.description = description;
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

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }
}
