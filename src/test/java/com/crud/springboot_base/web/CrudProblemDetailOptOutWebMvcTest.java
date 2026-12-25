package com.crud.springboot_base.web;

import com.crud.springboot_base.controller.BaseController;
import com.crud.springboot_base.services.BaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = CrudProblemDetailOptOutWebMvcTest.TestApp.class,
        properties = "springboot-base.problem-details.enabled=false"
)
@AutoConfigureMockMvc
class CrudProblemDetailOptOutWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BaseService<ItemDto, Long> itemService;

    @Test
    void getMissingResourceKeepsEmpty404WhenProblemDetailsAreDisabled() throws Exception {
        when(itemService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/items/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));
    }

    @SpringBootApplication
    static class TestApp {
        @Bean
        ItemController itemController(BaseService<ItemDto, Long> itemService) {
            return new ItemController(itemService);
        }
    }

    @RestController
    @RequestMapping("/api/items")
    static class ItemController extends BaseController<ItemDto, Long> {
        ItemController(BaseService<ItemDto, Long> service) {
            super(service);
        }
    }

    record ItemDto(Long id, String name) {
    }
}
