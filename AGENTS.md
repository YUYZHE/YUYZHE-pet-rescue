# Repository Guidelines

## Project Structure & Module Organization

`pet-rescue/` is the Java 17 Spring Boot backend. Domain code lives under `src/main/java/com/yu/petrescue/` in modules such as `animal`, `adoption`, `chat`, and `organization`. SQL is in `src/main/resources/db/`, MyBatis XML in `src/main/resources/mapper/`, and tests in `src/test/java/`.

`pet-rescue-mb/` is the mobile Vue 3 client; `pet-rescue-admin/` and `pet-rescue-platform/` are administrative clients. Frontend API clients, views, stores, types, and assets live below `src/`. Do not edit generated output, local MinIO data, `node_modules/`, or `target/`.

## Build, Test, and Development Commands

Run commands from the relevant application directory:

- `cd pet-rescue && docker compose up -d`: start MySQL, Redis, and MinIO.
- `cd pet-rescue && .\mvnw.cmd spring-boot:run`: run the backend locally.
- `cd pet-rescue && .\mvnw.cmd test`: execute the JUnit test suite.
- `cd pet-rescue && .\mvnw.cmd clean package`: build the backend JAR.
- `cd pet-rescue-mb && npm ci && npm run dev`: install locked dependencies and start Vite. Use the same workflow for either admin client.
- `npm run build`: type-check and create a production frontend bundle.

## Coding Style & Naming Conventions

Use four-space indentation for Java and two spaces for Vue/TypeScript. Java packages are lowercase; classes use PascalCase and suffixes such as `Controller`, `Service`, `Entity`, `Req`, and `Resp`. Keep code in its domain module; reserve `common` for shared behavior. Vue components use PascalCase, composables use `useXxx`, and API functions use camelCase ending in `Api`. Match the existing semicolon-based TypeScript style. No repository-wide formatter is configured; follow neighboring code.

## Testing Guidelines

Backend tests use Spring Boot Test/JUnit 5 and end in `Test`. Add focused tests for service and algorithm changes, plus context or contract tests for wiring changes. There is no coverage threshold or frontend test runner; `npm run build` is the minimum frontend check.

## Commit & Pull Request Guidelines

History favors Conventional Commit prefixes, especially `feat:`, with concise English or Chinese summaries; for example, `fix: prevent duplicate adoption review`. Applications have separate Git histories, so commit from the affected subproject. Pull requests should identify impacted apps, summarize behavior and schema/API changes, list verification commands, link issues, and include screenshots for UI changes.

## Security & Architecture

Keep the backend a modular monolith. Preserve RBAC user-role mappings, prefix tables with `pr_`, and name timestamps `created_at`/`updated_at`. Never commit credentials or captcha, database, MinIO, or token secrets. Avoid wildcard CORS or WebSocket origins in production.
