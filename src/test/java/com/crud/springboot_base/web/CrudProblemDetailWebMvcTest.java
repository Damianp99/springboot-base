package com.crud.springboot_base.web;

import com.crud.springboot_base.controller.BaseController;
import com.crud.springboot_base.services.BaseService;
import com.crud.springboot_base.validation.OnCreate;
import com.crud.springboot_base.validation.OnUpdate;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = CrudProblemDetailWebMvcTest.TestApp.class)
@AutoConfigureMockMvc
class CrudProblemDetailWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BaseService<ItemDto, Long> itemService;

    @Test
    void getMissingResourceReturns404ProblemDetail() throws Exception {
        when(itemService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/items/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("ID not found: 99"))
                .andExpect(jsonPath("$.instance").value("/api/items/99"));
    }

    @Test
    void updateMissingResourceReturns404ProblemDetail() throws Exception {
        when(itemService.update(org.mockito.ArgumentMatchers.eq(7L), org.mockito.ArgumentMatchers.any(ItemDto.class)))
                .thenThrow(new EntityNotFoundException("ID not found: 7"));

        mockMvc.perform(put("/api/items/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Updated","code":"C-1"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"));
    }

    @Test
    void postInvalidOnCreateBodyReturns400WithErrors() throws Exception {
        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void putInvalidOnUpdateBodyReturns400WithErrors() throws Exception {
        mockMvc.perform(put("/api/items/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ok","code":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.code").exists());
    }

    @Test
    void constraintViolationReturns400WithErrors() throws Exception {
        mockMvc.perform(get("/api/failures/constraint"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").value("must not be blank"));
    }

    @Test
    void optimisticLockingFailureReturns409ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/failures/optimistic"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    void dataIntegrityViolationReturns409ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/failures/integrity"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("The request conflicts with a data integrity constraint."));
    }

    @SpringBootApplication
    static class TestApp {
        @Bean
        ItemController itemController(BaseService<ItemDto, Long> itemService) {
            return new ItemController(itemService);
        }

        @Bean
        FailureController failureController() {
            return new FailureController();
        }
    }

    @RestController
    @RequestMapping("/api/items")
    static class ItemController extends BaseController<ItemDto, Long> {
        ItemController(BaseService<ItemDto, Long> service) {
            super(service);
        }
    }

    @RestController
    @RequestMapping("/api/failures")
    static class FailureController {
        @GetMapping("/constraint")
        void constraint() {
            var violations = Validation.buildDefaultValidatorFactory().getValidator().validate(new ConstrainedName(""));
            throw new ConstraintViolationException(violations);
        }

        @GetMapping("/optimistic")
        void optimistic() {
            throw new ObjectOptimisticLockingFailureException(ItemDto.class, 1L);
        }

        @GetMapping("/integrity")
        void integrity() {
            throw new DataIntegrityViolationException("duplicate key");
        }
    }

    static class ConstrainedName {
        @NotBlank
        private final String name;

        ConstrainedName(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }

    record ItemDto(
            Long id,
            @NotBlank(groups = {OnCreate.class, OnUpdate.class}) String name,
            @NotBlank(groups = OnUpdate.class) String code
    ) {
    }
}
