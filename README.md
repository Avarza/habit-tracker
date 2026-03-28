# Habit Tracker

Spring Boot project focused on habit tracking with business rules, tests and CI support.

## Domain

The application works with:

- `User`
- `Habit`
- `HabitEntry`

Main relationships:

- `User` 1:N `Habit`
- `Habit` 1:N `HabitEntry`

## Core Rules

1. Future completion dates are not allowed.
2. A habit cannot be recorded twice on the same date.
3. Habit creation requires a valid frequency.
4. Archived habits cannot accept new entries.
5. Streak is calculated from consecutive completion dates.

## API

Main endpoints:

- `POST /api/users`
- `GET /api/users`
- `GET /api/users/{userId}`
- `POST /api/users/{userId}/habits`
- `GET /api/users/{userId}/habits`
- `POST /api/users/{userId}/habits/{habitId}/entries`
- `GET /api/users/{userId}/habits/{habitId}/streak`
- `PATCH /api/users/{userId}/habits/{habitId}/archive`

## Architecture

The project uses a layered structure:

- `controller` for REST endpoints and input validation
- `service` for business logic
- `repository` for Spring Data JPA persistence
- `domain` for entities and enums
- `exception` for centralized API error handling

## Running Locally

Requirements:

- Java 17+
- Maven 3.9+

Commands:

```bash
mvn test
mvn verify
mvn spring-boot:run
```

## Test Strategy

The repository contains:

- unit tests for `HabitService`
- unit tests for `UserService`
- controller tests with `@WebMvcTest`
- integration tests with `@SpringBootTest` and H2

Test doubles are used where they add value:

- `Clock` is mocked to keep date rules deterministic
- repositories are mocked in unit tests
- `HabitService` is mocked in controller tests

Coverage is measured with JaCoCo and verified in CI.

## CI

GitHub Actions runs:

- build
- unit tests
- integration tests
- JaCoCo report generation
- artifact upload for the coverage report

## Example Requests

```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"jan.novak","email":"jan@example.com"}'

curl -X POST http://localhost:8080/api/users/1/habits \
  -H "Content-Type: application/json" \
  -d '{"name":"Meditation","frequency":"DAILY"}'

curl -X POST http://localhost:8080/api/users/1/habits/1/entries \
  -H "Content-Type: application/json" \
  -d '{"date":"2024-06-15"}'
```

## TDD Note

This repository is organized to demonstrate incremental delivery and test-first intent. The important part for defense is to explain how tests map to the business rules and how the implementation evolved step by step.
