## 🇬🇧 English

### 📚 Description
Spring CRUD Base is a modular library for Spring Boot applications that provides standardized abstraction for CRUD operations through generic services and controllers. It includes:

- Entity and DTO mapping via `EntityMapper`, with a default ModelMapper adapter
- Built-in pagination (`Pageable`)
- Dynamic filtering with `BaseRepository` and `JpaSpecificationExecutor`
- Optional `BaseAuditableEntity` with auditing timestamps and optimistic locking
- Logging via Slf4j
- Lifecycle hooks on create, update, and delete
- Easily overridable structure for custom logic

### 🚀 Requirements
- Java 21+
- Spring Boot 3.3.x

### ⚙️ Installation
```xml
<dependency>
  <groupId>com.crud</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 🛠 Integration
1. Extend `BaseServiceImpl<T, DTO, ID>` for business logic
2. Extend `BaseController<DTO, ID>` for REST controllers
3. Inject preconfigured `ModelMapper`, or inject a custom `EntityMapper`
4. Add DTO and repository per entity. Prefer `BaseRepository` when specification queries are needed
5. Override lifecycle hooks when create, update, or delete needs extra domain logic
6. Extend `BaseAuditableEntity` only when auditing or optimistic locking is required, then enable `@EnableJpaAuditing` or set `springboot-base.jpa.auditing.enabled=true`

### 🌐 Example
```java
@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController<UserDTO, Long> {
    public UserController(UserService service) {
        super(service);
    }
}
```

### 📌 Behavior notes
- `update(id, dto)` treats the path `id` as canonical and realigns entity identity before save.
- Missing entities raise `jakarta.persistence.EntityNotFoundException` in the service layer.
- Create, update, and delete invoke protected lifecycle hooks around persistence.
- Provide `EntityMapperFactory` or `EntityMapper` to replace the default ModelMapper adapter, including MapStruct mappers.
- `findAll(spec, pageable)` and `count(spec)` require a repository that implements `JpaSpecificationExecutor`, typically `BaseRepository`.
- JPA auditing is opt-in. Enable `@EnableJpaAuditing` or set `springboot-base.jpa.auditing.enabled=true` when entities extend `BaseAuditableEntity`. The library does not enable auditing by default.
- HTTP mapping is intentionally out of scope for this library; combine with [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`) to normalize it as RFC 9457 / RFC 7807 404 responses.