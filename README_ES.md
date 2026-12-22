## 🇪🇸 Español

### 📚 Descripción
Spring CRUD Base es una biblioteca modular para aplicaciones Spring Boot que proporciona una abstracción estandarizada para operaciones CRUD a través de servicios y controladores genéricos. Incluye:

- Mapeo Entity y DTO con `EntityMapper`, con adaptador ModelMapper por defecto
- Paginación con `Pageable`
- Filtrado dinamico con `BaseRepository` y `JpaSpecificationExecutor`
- `BaseAuditableEntity` opcional con timestamps de auditoria y optimistic locking
- Logging automático con Slf4j
- Hooks de ciclo de vida en create, update y delete
- Estructura fácilmente extensible

### 🚀 Requisitos
- Java 21+
- Spring Boot 3.3+

### ⚙️ Instalación
```xml
<dependency>
  <groupId>com.crud</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 🛠 Integración
1. Extiende `BaseServiceImpl<T, DTO, ID>` para la lógica
2. Extiende `BaseController<DTO, ID>` para los controladores REST
3. Inyecta `ModelMapper` configurado automáticamente o un `EntityMapper` propio
4. Añade DTO y repositorio para cada entidad. Prefiere `BaseRepository` cuando hagan falta consultas con specification
5. Sobrescribe los hooks de ciclo de vida cuando create, update o delete necesiten lógica de dominio adicional
6. Extiende `BaseAuditableEntity` solo si hacen falta auditoria u optimistic locking, y entonces activa `@EnableJpaAuditing` o define `springboot-base.jpa.auditing.enabled=true`

### 🌐 Ejemplo
```java
@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController<UserDTO, Long> {
    public UserController(UserService service) {
        super(service);
    }
}
```

### 📌 Notas de comportamiento
- `update(id, dto)` trata el `id` del path como canonico y realinea la identidad de la entidad antes de guardar.
- Si no existe la entidad, el service lanza `jakarta.persistence.EntityNotFoundException`.
- Create, update y delete invocan hooks protegidos alrededor de la persistencia.
- Proporciona `EntityMapperFactory` o `EntityMapper` para sustituir el adaptador ModelMapper por defecto, incluidos mappers MapStruct.
- `findAll(spec, pageable)` y `count(spec)` requieren un repositorio que implemente `JpaSpecificationExecutor`, normalmente `BaseRepository`.
- La auditoria JPA es opt-in. Activa `@EnableJpaAuditing` o define `springboot-base.jpa.auditing.enabled=true` cuando las entidades extiendan `BaseAuditableEntity`. La libreria no activa la auditoria por defecto.
- El mapeo HTTP queda fuera de alcance de esta libreria; junto con [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`) se normaliza como payload RFC 9457 / RFC 7807 404.