# Enterprise TodoList — Detailed Code Flow

This document explains the code flow for the `enterprise-todolist` microservice project in-depth. It covers architecture, configuration, file map, request lifecycle, class-level and method-level responsibilities, testing strategy, JaCoCo coverage notes and troubleshooting. Use this as the canonical developer reference for onboarding and deep debugging.

Last updated: 2026-06-13

---

Table of contents
- Project overview and architecture
- Module responsibilities and ports
- Key configuration files and important properties
- Request lifecycle (detailed sequence flows)
- Class-by-class explanation (controller, service, repository, entity, dto, exceptions)
- Common operations walkthrough (add, list, update, summary)
- Tests added and coverage strategy
- JaCoCo compatibility and fix applied
- Useful commands (PowerShell / Windows)
- Troubleshooting and FAQs
- File map (where to find things)
- Next steps and improvement ideas

---

Project overview and architecture

This project demonstrates a small enterprise-style microservice architecture composed of three main modules:

- `enterprise-todolist-eureka-server`
  - Acts as a Eureka service registry (Netflix Eureka). Services register and discover each other via this server.
  - Default port: `8761`.

- `enterprise-todolist-service`
  - The core microservice that exposes a TODO list REST API, persists to a database (H2 for local development), and contains the business logic.
  - Exposes its API under the controller base path: `/todolist/api/v1/user`.
  - Default port: `8081`.

- `enterprise-todolist-api-gateway`
  - Spring Cloud Gateway that acts as an API gateway and routes requests to downstream services using service IDs resolved through Eureka (e.g., `lb://ENTERPRISE-TODOLIST-SERVICE`).
  - Default port: `9090`.

Design goals
- Keep code modular and follow typical Spring Boot layering: Controller -> Service -> Repository -> DB.
- Demonstrate service discovery (Eureka) and dynamic routing (Gateway).
- Use H2 in-memory DB for easy developer testing and a console to inspect data.
- Provide resilient behavior with Resilience4j circuit-breaker on a sample method.
- Include unit tests (Mockito + JUnit) and coverage reporting (JaCoCo).

---

Module responsibilities and ports (at-a-glance)
- `enterprise-todolist-eureka-server`
  - Port: 8761
  - Main responsibilities: service registry, dashboard
- `enterprise-todolist-service`
  - Port: 8081 (configurable via `SERVER_PORT` env var)
  - Main responsibilities: provide TODO APIs, persistence, service registration
- `enterprise-todolist-api-gateway`
  - Port: 9090
  - Main responsibilities: route/aggregate requests to services via Eureka

---

Key configuration files and important properties

1) `enterprise-todolist-service/src/main/resources/application.yaml`

Important settings (highlights):
- server.port: 8081
- Datasource (H2 in-memory):
  - spring.datasource.url: `jdbc:h2:mem:enterprise_todolist;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`
  - spring.datasource.driver-class-name: `org.h2.Driver`
  - spring.datasource.username: `sa` (empty password)
  - spring.datasource.generate-unique-name: `false` (prevents Spring from creating a random DB name)
- H2 console:
  - spring.h2.console.enabled: true
  - spring.h2.console.path: /h2-console
- JPA:
  - spring.jpa.hibernate.ddl-auto: update
- Eureka client:
  - eureka.client.service-url.defaultZone: http://localhost:8761/eureka/

Why these H2 flags matter
- `DB_CLOSE_DELAY=-1` keeps the in-memory database alive until the JVM exits (default H2 behavior may close a DB when last connection is gone).
- `DB_CLOSE_ON_EXIT=FALSE` prevents H2 from auto-closing on VM exit hooks (useful for testing flows where shutdown hooks may run).
- `generate-unique-name: false` ensures the H2 console can connect using the DB name defined in the `url` (otherwise Spring generates a random name like `jdbc:h2:mem:d968d50c-...`).

2) `enterprise-todolist-eureka-server/src/main/resources/application.yaml`
- server.port: 8761
- eureka.client.register-with-eureka: false
- eureka.client.fetch-registry: false

This is a standalone Eureka server configuration.

3) `enterprise-todolist-api-gateway/src/main/resources/application.yaml`
- server.port: 9090
- spring.cloud.gateway.routes: defines the route `todo-service` -> `lb://ENTERPRISE-TODOLIST-SERVICE` with `Path=/todolist/**`
- eureka.client.service-url.defaultZone: http://localhost:8761/eureka/

---

Request lifecycle — detailed sequence flows

We'll describe the lifecycle for three common flows: Add task, List tasks (paged), Update task.

Sequence: Add task (POST /todolist/api/v1/user/add-list)
1. Client sends POST to `/todolist/api/v1/user/add-list` (via gateway or directly to service).
2. `TodoController.addTask(@Valid @RequestBody Todo task)` receives request and relies on validation annotations on `Todo` to validate fields.
3. Controller calls `TodoService.addTask(task)` (interface) which is implemented by `TodoServiceImpl`.
4. `TodoServiceImpl.addTask` performs business validations:
   - `totalEffortRequired` must be > 0, else throws `RuntimeException("Effort should be greater than 0")`.
   - `taskEndDate` must not be before `taskStartDate`, else throws `RuntimeException("End date cannot be before start date")`.
5. If validations pass, `todoRepository.save(task)` is invoked (the JPA repository persists the entity and returns the saved instance).
6. The controller returns the saved entity as the response.
7. H2 logs show table creation and the saved row; H2 console can inspect the DB.

Sequence: Get all tasks (GET /todolist/api/v1/user/list/all?page=0&size=5)
1. Client calls GET with paging params.
2. Controller calls `TodoService.getAllTasks(page, size)`.
3. `TodoServiceImpl.getAllTasks` creates a `Pageable` using `PageRequest.of(page, size, Sort.by("taskStartDate").descending())` and calls `todoRepository.findAll(pageable)`.
4. JPA returns a `Page<Todo>` and the controller returns it.

Sequence: Update task (PUT /todolist/api/v1/user/update/{taskName})
1. Client calls PUT `/update/{taskName}`.
2. Controller calls `TodoService.updateTask(taskName)`.
3. `TodoServiceImpl.updateTask` logic:
   - If `taskName.equals("fails")` the method throws `RuntimeException("Simulated service failure")` (this path is intentionally present to allow testing fallback behavior via Resilience4j).
   - Otherwise `todoRepository.findByTaskName(taskName)` returns a list.
   - If the list is empty, throw `ResourceNotFoundException("task not found")`.
   - Pick the first task (list.get(0)), compare `task.getTaskEndDate()` with `LocalDate.now()`.
     - If `taskEndDate.isBefore(now)` -> set `status = "PENDING"`.
     - Else -> set `status = "COMPLETED"`.
   - Call `todoRepository.save(task)` and return the updated entity.
4. The controller returns the updated entity.

Circuit Breaker & fallback
- `updateTask` is annotated with `@CircuitBreaker(name = "todoService", fallbackMethod = "fallBackMethod")` in `TodoServiceImpl`.
- If the circuit trips, Resilience4j will call the `fallBackMethod(String, Throwable)` method which returns a pre-defined `Todo` representing a fallback response.
- Unit tests call `fallBackMethod` directly to verify the fallback object shape; integration tests could verify automatic fallback behavior by simulating failures.

---

Class-by-class explanation (focus: `enterprise-todolist-service`)

1) Controller
- `com.enterprise.todoList.enterprise_todolist_service.controller.TodoController`
- Responsibilities:
  - Map REST endpoints to service methods.
  - Validate request payloads using `@Valid` on entity parameters.
  - Provide HTTP mapping for: add, list (paged), getByName, update and summary.
- Methods:
  - `addTask(Todo task)` -> POST /add-list
  - `getAllTodos(int page, int size)` -> GET /list/all
  - `getTodoById(String taskName)` -> GET /list/{taskName}
  - `updateTask(String taskName)` -> PUT /update/{taskName}
  - `getTaskSummary(String taskName)` -> GET /summary/{taskName}

2) Service interface
- `com.enterprise.todoList.enterprise_todolist_service.service.TodoService`
- Declares the contract for business operations: addTask, getAllTasks, getTask, updateTask, getTaskSummary.

3) Service implementation
- `com.enterprise.todoList.enterprise_todolist_service.serviceImpl.TodoServiceImpl`
- Uses `@Service`, `@RequiredArgsConstructor` and takes `TodoRepository` as a final field.
- Method breakdown and critical behavior:
  - `addTask(Todo task)`:
    - Validates `totalEffortRequired` and date ordering.
    - Persists entity via repository.
  - `getAllTasks(int page, int size)`:
    - Creates `PageRequest` with sort on `taskStartDate` descending.
    - Forwards to `todoRepository.findAll(pageable)`.
  - `getTask(String taskName)`:
    - Returns `todoRepository.findByTaskName(taskName)` (list might be empty).
  - `updateTask(String taskName)`:
    - Special-case `fails` for simulated failure.
    - If not found -> throw `ResourceNotFoundException`.
    - Update status based on end date and save.
  - `getTaskSummary(String taskName)`:
    - Map the first found `Todo` to `TodoDto` (includes taskName, description, status, totalEffortsRequired).
  - `fallBackMethod(String, Throwable)`:
    - Returns a fallback `Todo` with `taskName = "Fallback Task"`, `status = "SERVICE_UNAVAILABLE"`, `totalEffortRequired = 0`.

4) Repository
- `com.enterprise.todoList.enterprise_todolist_service.repository.TodoRepository`
- Extends `JpaRepository<Todo, Long>` and adds `List<Todo> findByTaskName(String taskName)`.
- No custom implementation is required — Spring Data JPA constructs queries from method names.

5) Entity
- `com.enterprise.todoList.enterprise_todolist_service.entity.Todo`
- Annotated with `@Entity`, `@Table(name = "todos")`.
- Fields and validations:
  - `id` (auto-generated primary key)
  - `taskName` (`@NotBlank`)
  - `taskDescription` (`@NotBlank`)
  - `taskStartDate`, `taskEndDate` (`@NotNull`)
  - `status` (`@NotBlank`)
  - `totalEffortRequired` (`@Min(1)`)

6) DTO
- `com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto` — builder-backed POJO with `taskName`, `taskDescription`, `taskStatus`, `totalEffortsRequired`.

7) Exceptions & handler
- `ResourceNotFoundException` extends `RuntimeException`.
- `GlobalExceptionHandler` annotated with `@ControllerAdvice` defines an `@ExceptionHandler(ResourceNotFoundException.class)` returning `ResponseEntity<String>` with `HttpStatus.NOT_FOUND`.

---

Common operations walkthrough (examples)

A. Add a task (curl example)

```powershell
curl -X POST "http://localhost:8081/todolist/api/v1/user/add-list" -H "Content-Type: application/json" -d @- <<'JSON'
{
  "taskName": "Demo Task",
  "taskDescription": "A short demo task",
  "taskStartDate": "2026-06-13",
  "taskEndDate": "2026-06-14",
  "status": "PENDING",
  "totalEffortRequired": 3
}
JSON
```

B. List tasks (paged)

```powershell
curl "http://localhost:8081/todolist/api/v1/user/list/all?page=0&size=5"
```

C. Update a task (PUT)

```powershell
curl -X PUT "http://localhost:8081/todolist/api/v1/user/update/Demo%20Task"
```

D. Task summary (DTO)

```powershell
curl "http://localhost:8081/todolist/api/v1/user/summary/Demo%20Task"
```

Note: If you run through the Gateway (9090), use `http://localhost:9090/todolist/...`.

---

Tests added and coverage strategy

Unit tests were added and expanded to cover important branches and logic paths.

Key test files:
- `src/test/java/com/enterprise_todolist_service/serviceImplTest/TodoServiceImplTest.java`
  - Covers addTask validation, getAllTasks paging, getTask, updateTask success and failure branches, fallback method and getTaskSummary.
- `src/test/java/com/enterprise_todolist_service/controllerTest/TodoControllerTest.java`
  - Verifies controller delegates to the service for all endpoints.
- `src/test/java/com/enterprise_todolist_service/exceptionTest/GlobalExceptionHandlerTest.java`
  - Verifies that `ResourceNotFoundException` is handled and returns 404 with message.
- `src/test/java/com/enterprise_todolist_service/modelTest/TodoDtoTest.java`
  - Verifies DTO builder and getters.
- `src/test/java/com/enterprise_todolist_service/entityTest/TodoEntityTest.java`
  - Verifies entity builder, getters and setters.

Testing guidance
- The tests use JUnit 5 (Jupiter) and Mockito for mocking.
- Run tests for the specific module using the included Maven wrapper.

Commands:

```powershell
cd enterprise-todolist-service
.\mvnw.cmd test
```

For a single test class:

```powershell
cd enterprise-todolist-service
.\mvnw.cmd -Dtest=TodoServiceImplTest test
```

---

JaCoCo compatibility and fix applied

Issue encountered
- When running `mvn test jacoco:report` on recent JDKs (>= 17 or 20), JaCoCo instrumentation failed with `Unsupported class file major version 64` because the JaCoCo version used originally in the project (0.8.7) did not support newer JVM bytecode versions produced by more recent JDKs and by generated mock classes from Mockito/ByteBuddy.

Fix implemented
- Bumped `jacoco-maven-plugin` to `0.8.10` in `enterprise-todolist-service/pom.xml` — this version supports newer class file versions and prevents instrumentation errors.

How to generate a coverage report

```powershell
cd enterprise-todolist-service
.\mvnw.cmd test jacoco:report
# Open the report at:
# enterprise-todolist-service/target/site/jacoco/index.html
```

If you still face instrumentation errors with an even newer JDK, upgrade to a JaCoCo version that supports that JDK or run tests with a supported JDK.

---

Useful commands (PowerShell)
- Start Eureka:

```powershell
cd enterprise-todolist-eureka-server
.\mvnw.cmd -DskipTests spring-boot:run
```

- Start Todo Service:

```powershell
cd enterprise-todolist-service
.\mvnw.cmd -DskipTests spring-boot:run
# or change port temporarily:
$env:SERVER_PORT=8082; .\mvnw.cmd -DskipTests spring-boot:run
```

- Start API Gateway:

```powershell
cd enterprise-todolist-api-gateway
.\mvnw.cmd -DskipTests spring-boot:run
```

- View H2 Console (service on 8081): http://localhost:8081/h2-console
- View Swagger (service on 8081): http://localhost:8081/swagger-ui.html

---

Troubleshooting and FAQs

Q: H2 console says "Database not found" when connecting to `jdbc:h2:mem:enterprise_todolist`.
- A: Confirm the service is running in the same JVM and the DB name is the same. Check service logs for the H2 console line which includes the actual DB URL. Ensure `spring.datasource.generate-unique-name=false` is configured and `DB_CLOSE_DELAY=-1` is present so the DB exists when you connect.

Q: "Port 8081 already in use" when starting the service.
- A: Use `netstat -ano | findstr ":8081"` to find PID and kill it, or run the service on another port using `$env:SERVER_PORT`.

Q: JaCoCo instrumentation errors (Unsupported major version).
- A: Update `jacoco-maven-plugin` to a compatible version (done: `0.8.10`) or use an earlier JDK.

Q: I get validation errors from controller when calling addTask.
- A: `Todo` entity has validation annotations. Use valid JSON (taskName, taskDescription, taskStartDate, taskEndDate, status, totalEffortRequired) and ensure dates are valid ISO date strings.

---

File map — where to look (key files)

- `enterprise-todolist-service`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/controller/TodoController.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/service/TodoService.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/serviceImpl/TodoServiceImpl.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/repository/TodoRepository.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/entity/Todo.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/dto/TodoDto.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/exception/ResourceNotFoundException.java`
  - `src/main/java/com/enterprise/todoList/enterprise_todolist_service/exception/GlobalExceptionHandler.java`
  - `src/main/resources/application.yaml` (configuration)

- `enterprise-todolist-eureka-server`
  - `src/main/java/.../EnterpriseTodolistEurekaServerApplication.java` (main)
  - `src/main/resources/application.yaml`

- `enterprise-todolist-api-gateway`
  - `src/main/java/.../EnterpriseTodolistApiGatewayApplication.java`
  - `src/main/resources/application.yaml`

- Tests
  - `enterprise-todolist-service/src/test/java/...` (service, controller, dto, entity tests added)

---

```text
[End of CODE_FLOW.md]
```
