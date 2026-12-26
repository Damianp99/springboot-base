package com.crud.springboot_base.controller;

import com.crud.springboot_base.filter.FilterSpecificationBuilder;
import com.crud.springboot_base.services.BaseService;
import com.crud.springboot_base.support.FilterableItem;
import com.crud.springboot_base.support.FilterableItemDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.crud.springboot_base.filter.FilterOperator.EQ;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = BaseCrudFilterOptOutWebMvcTest.TestApp.class,
        properties = "springboot-base.problem-details.enabled=false"
)
@AutoConfigureMockMvc
class BaseCrudFilterOptOutWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BaseService<FilterableItemDto, Long> service;

    @Test
    void invalidFilterStillReturns400WhenProblemDetailsDisabled() throws Exception {
        mockMvc.perform(get("/api/optout-items").param("disallowed", "value"))
                .andExpect(status().isBadRequest());
    }

    @SpringBootApplication
    static class TestApp {

        private static final FilterSpecificationBuilder<FilterableItem> FILTERS =
                FilterSpecificationBuilder.<FilterableItem>builder()
                        .allow("name", String.class, EQ)
                        .build();

        @RestController
        @RequestMapping("/api/optout-items")
        static class OptOutController extends BaseController<FilterableItemDto, Long> {
            OptOutController(BaseService<FilterableItemDto, Long> service) {
                super(service);
            }

            @Override
            protected FilterSpecificationBuilder<?> filterBuilder() {
                return FILTERS;
            }
        }
    }
}
