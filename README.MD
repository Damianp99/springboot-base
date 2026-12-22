# Spring CRUD Base

A lightweight Java library for standardized CRUD logic in Spring Boot applications. It provides generic controller and service layers, DTO mapping with ModelMapper, pagination support, and logging, so it plugs into REST APIs quickly and stays easy to maintain.

---

## 📦 Features
- Generic `BaseService` and `BaseController` for reusable CRUD endpoints
- Entity and DTO mapping via `EntityMapper`, with a default **ModelMapper** adapter
- REST pagination via Spring's `Pageable`
- Dynamic filtering via `BaseRepository` and `JpaSpecificationExecutor`
- Optional `BaseAuditableEntity` with auditing timestamps and optimistic locking
- Built-in logging with **Slf4j**
- Auto-configuration for `ModelMapper` and `EntityMapperFactory` with consumer override support
- Lifecycle hooks on create, update, and delete for subclass customization
- Minimal setup, easily extended

## 🚀 Quick Setup
```xml
<dependency>
  <groupId>com.crud</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

> No extra configuration needed. Extend the base classes and inject `ModelMapper`, or inject a custom `EntityMapper`.

### Service behavior contract
- `update(id, dto)` keeps the path `id` as the source of truth.
- Missing resources throw `jakarta.persistence.EntityNotFoundException` from the service layer.
- `BaseServiceImpl` invokes `beforeCreate` / `afterCreate`, `beforeUpdate` / `afterUpdate`, and `beforeDelete` / `afterDelete` around persistence.
- HTTP error rendering is intentionally delegated to the host app or companion libraries such as [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`).

### Mapping
- Default mapping uses ModelMapper through `ModelMapperEntityMapper`.
- Provide an `EntityMapperFactory` bean to replace the default factory.
- Implement `EntityMapper<E, D>` (for example with MapStruct) and pass it to the `BaseServiceImpl` constructor.

### Filtering
- Extend `BaseRepository<E, ID>` to inherit `JpaRepository` methods and `JpaSpecificationExecutor`.
- Call `findAll(spec, pageable)` or `count(spec)` on `BaseService`. Results are mapped through `EntityMapper`.
- Existing repositories that only extend `JpaRepository` keep working with `findAll(Pageable)` and the other CRUD methods.

### Auditing
- Extend `BaseAuditableEntity` only on entities that need `createdAt`, `updatedAt`, and `@Version`.
- Entities that do not extend `BaseAuditableEntity` keep their current mapping.
- Enable auditing in the consumer application. This library does not turn it on by default, which keeps slice tests such as `@WebMvcTest` free of auditing infrastructure.

```java
@SpringBootApplication
@EnableJpaAuditing
public class Application {
}
```

Alternatively set the opt-in property:

```properties
springboot-base.jpa.auditing.enabled=true
```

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
