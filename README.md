# Car Service Management System

A Spring Boot 4 application for managing car repair orders with PostgreSQL, Spring Data JPA, and Flyway. Domain entities are anemic; validations and order workflows are handled by `CarService`.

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

Flyway applies database migrations on startup. The command-line demo loads previously saved orders, creates and completes a repair order, and exercises batch task validation. Data persists in the `pgdata` Docker volume between application restarts.

Configure the datasource in `src/main/resources/application.properties` if your PostgreSQL credentials differ from the Docker Compose settings.

## Tests

```shell
mvn test
```
