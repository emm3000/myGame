# Backend architecture

The map of the backend, `apps/backend`. The decision and its reasons are ADR 069 (`docs/adr/069-the-backend-moves-to-spring-boot-in-java.md`); the laws are `.claude/rules/backend-architecture.md`, the style `.claude/rules/java-style.md`, the tests `.claude/rules/backend-testing.md`, the commands and traps `apps/backend/CLAUDE.md`. This file holds the layout only, and names only what exists.

## The modules

| Module | What it holds |
|---|---|
| `core` | The `domain` and `application` layers, on `spring-context` and `spring-tx` alone. No feature has reached it yet |
| `app` | The `infrastructure` layer and Spring Boot, on `core`: `BackendApplication`, the entry point, at the root of `com.emm.mygame.backend`, and `application.properties`, which runs Spring MVC on virtual threads |

## The features

Every package sits under `com.emm.mygame.backend`, feature first, then the layer, then one package per technology in `infrastructure`.

| Feature | Package | What it holds |
|---|---|---|
| `platform` | `platform.infrastructure.http` | `HealthController`, which answers `GET /health` with `HealthResponse`; `SpringMvcExceptionHandler`, the advice that answers what Spring MVC would answer by itself as Hono does: an unknown path and a known path asked with another method get `404 Not Found` as plain text, and a handler that throws gets a 500 with no body |

## The tests

| Where | What it holds |
|---|---|
| `com.emm.mygame.backend` | `ArchitectureRules` and its test, the layer and shape rules of ArchUnit; `CheckstyleConfigurationTest`, which checks the Checkstyle configuration; `BackendApplicationTest`, which starts the context |
| `com.emm.mygame.backend.platform.infrastructure.http` | The MockMvc tests of the health endpoint and of the advice; `FailingHandlerTest` holds the one test-only controller, which throws |
| `com.emm.mygame.fixtures` | The classes `ArchitectureRulesTest` checks the rules against |
