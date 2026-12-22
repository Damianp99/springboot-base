# Spring CRUD Base

Libreria generica per la gestione CRUD in Spring Boot con supporto a DTO, EntityMapper, paginazione e logging.

---

## 🇮🇹 Italiano

### 📚 Descrizione
Spring CRUD Base è una libreria modulare per applicazioni Spring Boot che fornisce un'astrazione standardizzata per gestire le operazioni CRUD tramite controller e servizi generici, con supporto per:

- Mapping Entity e DTO tramite `EntityMapper`, con adapter ModelMapper predefinito
- Logging automatico con Slf4j
- Paginazione REST `Pageable`
- Filtri dinamici con `BaseRepository` e `JpaSpecificationExecutor`
- `BaseAuditableEntity` opzionale con timestamp di auditing e optimistic locking
- Hook di ciclo di vita su create, update e delete
- Override semplice per controller o logiche custom

### 🚀 Requisiti
- Java 21 o superiore
- Spring Boot 3.3+

### ⚙️ Installazione
```xml
<dependency>
  <groupId>com.crud</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 🛠 Integrazione
1. Estendi `BaseServiceImpl<T, DTO, ID>` per la logica CRUD
2. Estendi `BaseController<DTO, ID>` per i controller
3. Inietta `ModelMapper` (già configurato tramite auto-config) oppure un `EntityMapper` custom
4. Aggiungi DTO e repository per ogni entità. Preferisci `BaseRepository` quando servono query con specification
5. Sovrascrivi gli hook di ciclo di vita quando create, update o delete richiedono logica di dominio aggiuntiva
6. Estendi `BaseAuditableEntity` solo se servono auditing o optimistic locking, poi abilita `@EnableJpaAuditing` oppure imposta `springboot-base.jpa.auditing.enabled=true`

### 🌐 Esempio
```java
@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController<UserDTO, Long> {
    public UserController(UserService service) {
        super(service);
    }
}
```

### 📌 Note di comportamento
- `update(id, dto)` considera canonico l'`id` del path e riallinea l'identita dell'entita prima del salvataggio.
- Se la risorsa non esiste, il service solleva `jakarta.persistence.EntityNotFoundException`.
- Create, update e delete invocano hook protetti intorno alla persistenza.
- Fornisci `EntityMapperFactory` o `EntityMapper` per sostituire l'adapter ModelMapper predefinito, inclusi mapper MapStruct.
- `findAll(spec, pageable)` e `count(spec)` richiedono un repository che implementa `JpaSpecificationExecutor`, in genere `BaseRepository`.
- L'auditing JPA e opt-in. Abilita `@EnableJpaAuditing` oppure imposta `springboot-base.jpa.auditing.enabled=true` quando le entita estendono `BaseAuditableEntity`. La libreria non attiva l'auditing di default.
- La traduzione HTTP e fuori scope per questa libreria; in combinazione con [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`) viene normalizzata in payload RFC 9457 / RFC 7807 404.