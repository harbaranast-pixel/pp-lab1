# Car Service Management System

A Spring Boot 4 REST API application for managing car repair orders with PostgreSQL, Spring Data JPA, and Flyway. The rich domain model enforces entity invariants, maintains associations, and owns repair-order lifecycle transitions. `AutoRepairService` acts as the unified service facade over `ClientService`, `CarService`, `MechanicService`, and `RepairOrderService`, while `CarServiceApplication` starts the web server on port `8080`.

## Requirements

- JDK 27
- Apache Maven
- Docker Compose

## Run

Start PostgreSQL and the application:

```shell
docker compose up -d postgres
mvn spring-boot:run
```

Flyway applies database migrations automatically on startup, and data persists in the `pgdata` Docker volume between restarts. Configure the datasource in `src/main/resources/application.properties` if your PostgreSQL credentials differ from the Docker Compose settings.

## REST API

- **Clients (`/api/clients`)**: register clients (`POST`), get by ID (`GET /{id}`), search by phone (`GET /search?phone=...`)
- **Cars (`/api/cars`)**: register cars (`POST`), get by VIN (`GET /{vinCode}`)
- **Mechanics (`/api/mechanics`)**: register mechanics (`POST`), get by ID (`GET /{id}`)
- **Repair Orders (`/api/orders`)**: create orders (`POST`), list or filter by status (`GET`, `GET ?status=...`), get order details (`GET /{id}`), calculate commercial cost (`GET /{id}/commercial-cost`), add single or batch tasks (`POST /{id}/tasks`, `POST /{id}/tasks/batch`), manage lifecycle transitions (`diagnose`, `approve`, `mechanic`, `start`, `complete`, `cancel`), and complete individual tasks (`POST /{id}/tasks/{taskId}/complete`)

Ready-to-run HTTP requests covering positive and negative scenarios are available in `http/car-service.http`.

## Tests

| Command | Scope |
|---|---|
| `mvn test` | Unit/controller tests only. Integration and E2E tests are excluded by the default Surefire groups. |
| `mvn test -Pintegration` | PostgreSQL integration tests, tagged `integration`, using the Testcontainers singleton database. |
| `mvn test -Pe2e` | Pure HTTP E2E tests, tagged `e2e`, running the application on a random port and PostgreSQL in Testcontainers. |
| `mvn test -Pall-tests` | Unit, integration, and E2E tests in one run. |

Test data uses unique UUIDs for phones, VINs, names, and order records to avoid collisions between runs. The PostgreSQL container is shared through `AbstractPostgresTest` for faster, isolated database test setup.

E2E tests do not use `@Transactional`: the HTTP request crosses from the test process into an embedded Tomcat server, so a test transaction would not be the same transaction used by controller and service methods. UUID-based data separation prevents cross-test interference.

Business-rule failures use `409 Conflict` rather than `422 Unprocessable Content` because the request is syntactically valid; it conflicts with the current domain state or uniqueness constraint.