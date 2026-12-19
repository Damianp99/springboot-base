## 🇪🇸 Español

### 📚 Descripción
Spring CRUD Base es una biblioteca modular para aplicaciones Spring Boot que proporciona una abstracción estandarizada para operaciones CRUD a través de servicios y controladores genéricos. Incluye:

- Mapeo Entity ↔ DTO con ModelMapper
- Paginación con `Pageable`
- Logging automático con Slf4j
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
3. Inyecta `ModelMapper` configurado automáticamente
4. Añade DTO y repositorio para cada entidad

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
- El mapeo HTTP queda fuera de alcance de esta libreria; junto con [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`) se normaliza como payload RFC 9457 / RFC 7807 404.