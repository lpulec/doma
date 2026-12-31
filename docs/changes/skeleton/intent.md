## 1. Application skeleton

A small task to verify the workflow. It contains no business logic.

**Scope**
- `backend/`: Spring Boot 4.2, Java 27, Maven Wrapper, directory structure according to the hexagonal architecture (`application/`, `domain/`, `adapters/`).
- PostgreSQL 19 in Docker (`docker-compose.yml`), Flyway with a first empty migration, `ddl-auto=validate`.
- The `GET /api/health` endpoint described in `docs/openapi/service.yaml`.
- `frontend/`: Angular 22 (standalone, zoneless), Angular Material, Tailwind 4, `cs` localization.
- App shell with navigation: a single item **Vaření**, selected by default, with an empty page.
- Instructions for running (README or `docs/`).

**How to verify**
- `docker compose up`, the BE and FE can be started according to the instructions.
- `GET /api/health` returns OK.
- The FE shows the navigation with Vaření selected, at the bottom on mobile and on the side on desktop.
- The build and tests of the BE and FE pass.
