package com.crud.springboot_base.controller;

import com.crud.springboot_base.services.BaseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseControllerTest {

    @Mock
    private BaseService<TestDto, Long> service;

    private TestController controller;

    @BeforeEach
    void setUp() {
        controller = new TestController(service);
    }

    @Test
    void listDelegatesToServiceAndReturnsPage() {
        PageRequest pageable = PageRequest.of(0, 2);
        Page<TestDto> page = new PageImpl<>(List.of(new TestDto(1L, "Alice"), new TestDto(2L, "Bob")), pageable, 2);
        when(service.findAll(pageable)).thenReturn(page);

        Page<TestDto> result = controller.list(pageable);

        assertThat(result).isSameAs(page);
    }

    @Test
    void getReturns200WhenEntityExists() {
        TestDto dto = new TestDto(1L, "Alice");
        when(service.findById(1L)).thenReturn(Optional.of(dto));

        ResponseEntity<TestDto> response = controller.get(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(dto);
    }

    @Test
    void getReturns404WhenEntityMissing() {
        when(service.findById(99L)).thenReturn(Optional.empty());

        ResponseEntity<TestDto> response = controller.get(99L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    void createReturns201WithPersistedBody() {
        TestDto input = new TestDto(null, "Alice");
        TestDto saved = new TestDto(7L, "Alice");
        when(service.save(input)).thenReturn(saved);

        ResponseEntity<TestDto> response = controller.create(input);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(saved);
    }

    @Test
    void updateReturns200WithUpdatedBody() {
        TestDto input = new TestDto(99L, "Updated");
        TestDto updated = new TestDto(42L, "Updated");
        when(service.update(42L, input)).thenReturn(updated);

        ResponseEntity<TestDto> response = controller.update(42L, input);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(updated);
    }

    @Test
    void deleteReturns204AndDelegatesToService() {
        ResponseEntity<Void> response = controller.delete(42L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(service).deleteById(42L);
    }

    private static class TestController extends BaseController<TestDto, Long> {
        private TestController(BaseService<TestDto, Long> service) {
            super(service);
        }
    }

    private record TestDto(Long id, String name) {
    }
}
