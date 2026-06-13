Enterprise TodoList — Demo & Quickstart

This DEMO guide walks you through the project architecture, how to run the system locally, quick API demos (curl), inspecting the H2 console and Swagger UI, running unit tests and generating a JaCoCo coverage report, and common troubleshooting tips.

Goal
- Provide a hands-on demo-style README so a developer can clone the repository and run the whole microservice demo locally in minutes.

Contents
- Project overview
- Prerequisites
- Start the services (Eureka, Todo Service, API Gateway)
- Demo API calls (curl examples)
- H2 Console & Swagger UI
- Running tests & generating coverage report
- Troubleshooting & FAQ
- Next steps

1) Project overview

This repository is a small microservice example (TODO list) composed of three Spring Boot modules:

- `enterprise-todolist-eureka-server` — Eureka service registry (port 8761)
- `enterprise-todolist-service` — Core TODO microservice with REST API, H2 in-memory DB, JPA, Resilience4j (default port 8081)
- `enterprise-todolist-api-gateway` — Spring Cloud Gateway that routes to services using Eureka (port 9090)

High-level request flow:
Client -> API Gateway -> Eureka (service discovery) -> TODO Service -> Repository -> H2 DB

Key features implemented
- Simple REST API for managing TODOs (add, list, update, summary)
- H2 in-memory database with console access
- Eureka for service discovery
- Spring Cloud Gateway for routing
- Resilience4j Circuit Breaker on update path with fallback
- Unit tests (Mockito + JUnit) and JaCoCo coverage report

2) Prerequisites

- Git (optional, if cloning)
- Java 17+ (project built for Java 17 in pom; tested on more recent JDKs; if you use Java 20+ you may need the jacoco plugin version updated — this repo already includes the needed bump)
- Maven or use the included Maven wrapper (recommended)
- PowerShell on Windows (instructions below show PowerShell commands)

3) Start the services (in this order)

Open three PowerShell windows or tabs — one for each module.

A. Start Eureka server (port 8761)

```powershell
cd enterprise-todolist-eureka-server
.\mvnw.cmd -DskipTests spring-boot:run
```

B. Start Todo Service (port 8081 by default)

```powershell
cd enterprise-todolist-service
.\mvnw.cmd -DskipTests spring-boot:run
```

If port 8081 is already in use, run on a different port:

```powershell
cd enterprise-todolist-service
$env:SERVER_PORT=8082; .\mvnw.cmd -DskipTests spring-boot:run
```

C. Start API Gateway (port 9090)

```powershell
cd enterprise-todolist-api-gateway
.\mvnw.cmd -DskipTests spring-boot:run
```

Notes:
- The services rely on Eureka at `http://localhost:8761/eureka/` (see each module's `application.yaml`).
- If you don't want to use the gateway you can call the service directly on port 8081 (or 8082 if you changed it).

4) Demo API calls (curl)

Replace ports as needed if you changed them.

A. Add a TODO (POST)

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

Expected: JSON response with persisted entity (id assigned).

B. List todos (paged)

```powershell
curl "http://localhost:8081/todolist/api/v1/user/list/all?page=0&size=5"
```

C. Get todos by name

```powershell
curl "http://localhost:8081/todolist/api/v1/user/list/Demo%20Task"
```

D. Update a task (simply toggles status based on end date)

```powershell
curl -X PUT "http://localhost:8081/todolist/api/v1/user/update/Demo%20Task"
```

E. Get task summary (DTO)

```powershell
curl "http://localhost:8081/todolist/api/v1/user/summary/Demo%20Task"
```

Tip: You can call the same endpoints through the API Gateway if all services are running and registered with Eureka using:

```powershell
curl "http://localhost:9090/todolist/api/v1/user/list/all"
```

5) H2 Console & Swagger UI

H2 Console
- URL (default service port 8081): http://localhost:8081/h2-console
- JDBC URL (configured): `jdbc:h2:mem:enterprise_todolist`
- Username: `sa` / Password: (empty)
- Important: The application must be running and own the in-memory DB for the console to connect. If you see "Database not found" errors, ensure `spring.datasource.generate-unique-name=false` has been set (this repo already configures that) and that the app started the DB in the same JVM instance.

Swagger UI
- If `enterprise-todolist-service` is running, visit:
  - http://localhost:8081/swagger-ui.html
- The gateway may also expose swagger depending on configuration — check `application.yaml`.

6) Running tests & generating coverage report

Run tests only for the service module (recommended):

```powershell
cd enterprise-todolist-service
.\mvnw.cmd test
```

Run tests and generate JaCoCo report:

```powershell
cd enterprise-todolist-service
.\mvnw.cmd test jacoco:report
```

Open report (HTML):
- `enterprise-todolist-service/target/site/jacoco/index.html`
- Or inspect CSV: `enterprise-todolist-service/target/site/jacoco/jacoco.csv`

Notes about JaCoCo and Java versions
- If you run tests with a very new JDK (Java 20+), you may see JaCoCo instrumentation errors unless the plugin supports that bytecode version. This repo contains a fix (jacoco-maven-plugin bumped to 0.8.10) to handle newer bytecode.

7) Troubleshooting & FAQ

A. H2: "Database not found" (e.g., Database "mem:enterprise_todolist" not found)
- Cause: H2 in-memory DB names are per-JVM and Spring Boot sometimes generates a unique name. If you visit the H2 console and try to connect to `jdbc:h2:mem:enterprise_todolist` but the app created a different random DB name, you'll get this error.
- Fix:
  1. Ensure the app is running in the same JVM and did create `enterprise_todolist` (check application logs; they should show H2 console available and the actual DB URL).
  2. Set a fixed DB name in `application.yaml` and set `spring.datasource.generate-unique-name=false` (already configured in this repo).
  3. Use `;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE` to keep the DB alive for the duration you need.

B. Port already in use (Web server failed to start)
- Find the process listening on the port: `netstat -ano | findstr ":8081"` and kill the PID, or start the service on a different port using the `SERVER_PORT` environment variable.

C. JaCoCo instrumentation errors with modern JDKs
- Error: `Unsupported class file major version 64` — means JaCoCo can't instrument some classes under the JDK you used.
- Fix: Use a JaCoCo plugin version that supports your JDK (this project uses `0.8.10`). If you still see issues, upgrade JaCoCo or run tests with a supported JDK.

8) Notes about tests & coverage

- Unit tests are present for the service business logic and controller delegation. They use JUnit Jupiter + Mockito.
- The `TodoServiceImplTest` covers most service logic; additional tests for controllers, DTOs, entity builders, and the global exception handler were added to increase coverage.
- If coverage remains below your target (e.g., 80%), inspect the JaCoCo report HTML and add targeted unit tests for untested branches or small integration tests (`@SpringBootTest`) to raise line coverage.

