# Spring CRUD Base

A lightweight Java library for standardized CRUD logic in Spring Boot applications. It provides generic controller and service layers, DTO mapping with ModelMapper, pagination support, and logging, so it plugs into REST APIs quickly and stays easy to maintain.

---

## 📦 Features
- Generic `BaseService` and `BaseController` for reusable CRUD endpoints
- Entity ↔ DTO mapping via **ModelMapper**
- REST pagination via Spring's `Pageable`
- Built-in logging with **Slf4j**
- Auto-configuration for `ModelMapper` with consumer override support
- Minimal setup, easily extended

## 🚀 Quick Setup
```xml
<dependency>
  <groupId>com.crud</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

> No extra configuration needed. Just extend the base classes and inject `ModelMapper`.

### Service behavior contract
- `update(id, dto)` keeps the path `id` as the source of truth.
- Missing resources throw `jakarta.persistence.EntityNotFoundException` from the service layer.
- HTTP error rendering is intentionally delegated to the host app or companion libraries such as [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`).

### Testing conventions
- Structure tests with clear Arrange/Act/Assert intent.
- Prefer AssertJ for readable, high-signal failure messages.
- Use `@Nested` to model behavior contexts (`when_missing_entity`, `when_id_mismatch`, etc.).
- Reserve Mockito verification for meaningful interactions, not implementation trivia.
- Keep one web-level compatibility test for cross-library contracts and focused unit tests for service branches.

---

### English
[English Documentation (README_EN.md)](README_EN.md)

### Italian
[Italian Documentation (README_IT.md)](README_IT.md)

### Spanish
[Spanish Documentation (README_ES.md)](README_ES.md)
