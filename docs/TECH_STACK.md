# Doma: technology stack

This document describes the basic technologies of the Doma application.

## Overview

| Layer | Technology | Version |
|---|---|---|
| Frontend | Angular | 22.x (latest minor) |
| UI components | Angular Material + Angular CDK | 22.x (same as Angular) |
| Styles | Tailwind CSS | 4.x |
| Backend | Java | 27 |
| Backend framework | Spring Boot | 4.2.x |
| Backend build | Maven | 3.9+ (min. 3.6.3) |
| Database | PostgreSQL | 19 |

## Frontend

### Angular 22

- The latest stable major version. Angular has moved to a yearly cycle, the next major (v23) is expected around June 2027. Version 22 has active support until June 2027 and LTS until June 2028.
- The application is created through the Angular CLI (`ng new`) with the default settings of version 22.
- **Standalone components**, no NgModules.
- **Signals** as the basis of state and reactivity. Without zone.js (zoneless) and with OnPush, which is the default in version 22.
- **Signal Forms** for forms (recipe, meal plan, household settings).
- **`httpResource` / `resource()`** for loading data from the API, `HttpClient` on top of the Fetch API.
- The new template syntax (`@if`, `@for`, `@defer`) and lazy loading of routes by area (Stravování, others later).
- State across screens: signal services. If the state becomes more complex, NgRx SignalStore can be added.

### Design and UI

The goal is a modern, clean look that works mainly on mobile (shopping in a shop) and well on desktop too.

- **Angular Material (Material 3)** for ready-made accessible components: navigation, dialogs, form controls, lists, date picker, snackbar. The theme is set through design tokens (colours, typography, rounding), including light and dark mode.
- **Angular CDK** for custom interactive elements, for example dragging meals in the meal plan.
- **Tailwind CSS 4** for layout, spacing and responsiveness. Components stay from Material, Tailwind handles the page layout.
- **Mobile-first**: bottom navigation on mobile, side navigation on desktop. Large touch targets for checking items off in the shop.
- Icons: Material Symbols.
- Localization: Czech (`cs`) for dates, numbers and currency (Kč).

### Offline and PWA

The assignment requires the shopping list to work in the shop even without a signal.

- The application will be a **PWA** (`@angular/service-worker`): installation to the phone's home screen and application cache.
- The shopping list data are stored locally in **IndexedDB** and changes (checked-off items) are synchronized to the server once the connection is restored.

### Frontend tools

- Node.js in an LTS version according to the Angular 22 compatibility table, npm as the package manager.
- Build: Angular CLI (esbuild / Vite).
- Unit tests: **Vitest** (the default test runner of the Angular CLI).
- E2E tests: **Playwright**.
- Code quality: **angular-eslint** and **Prettier**, TypeScript in strict mode.

## Backend

### Java 27

- The current JDK release (GA 15 September 2026). Modern language features are used: records, sealed types, pattern matching, virtual threads.
- Preview features are not used in production code.
- Note: Java 27 is not an LTS and its support ends with the release of JDK 28 (March 2027). A continuous move to the next version is therefore expected, or a return to an LTS (Java 25) if needed.

### Spring Boot 4.2

- The latest stable version (4.2.0 released on 19 November 2026), built on Spring Framework 7.1. It officially supports Java 17 to 27.
- Dependency versions are managed by the Spring Boot BOM (`spring-boot-starter-parent`).
- REST API on top of Spring MVC, HTTP client `RestClient` (`RestTemplate` is deprecated in 4.2).
- Database access: Spring Data JPA (Hibernate) and the PostgreSQL driver.

### Maven

- Build through Maven with the **Maven Wrapper** (`mvnw`), so that everyone uses the same version.
- `maven-compiler-plugin` with `<release>27</release>`.
- Running and packaging through `spring-boot-maven-plugin` (an executable JAR, or an OCI image through Buildpacks).

## Database

### PostgreSQL 19

- The latest stable major version (released on 19 November 2026).
- One database for the whole application. Data are separated by household (every record belongs to a specific household).
- For local development and tests PostgreSQL runs in a container (Docker).

## Repository structure

```
doma/
├── backend/    # Spring Boot application (Maven)
├── frontend/   # Angular application
└── docs/       # assignment and technical documentation
```

## Decisions from the application skeleton

- **DB migrations:** Flyway (`src/main/resources/db/migration`), `ddl-auto=validate`.
- **Security:** Spring Security (`spring-boot-starter-security-oauth2-client`), its JWT library signs the sign-in token.
- **Object mapping:** MapStruct 1.7 (annotation processor in `maven-compiler-plugin`).
- **Boilerplate:** Lombok (without `@Data`), its processor runs before MapStruct with `lombok-mapstruct-binding`.
- **API:** contract-first, a hand-written `docs/openapi/service.yaml` (OpenAPI 3.1). The backend generates the API interface from it (`openapi-generator-maven-plugin`, `interfaceOnly`), the frontend generates TypeScript types (`openapi-typescript`, script `npm run generate:api`).
- **Backend tests:** integration tests (`*IT`, maven-failsafe) with Testcontainers (`postgres:19`).
- **E2E:** Playwright against the mock server (port 4300), mobile, tablet and desktop viewports.
- **Local development:** Docker Compose runs only PostgreSQL, the BE and FE run locally. Dev proxy `/api` → `localhost:8080`.
- **Navigation:** a floating bottom bar below 768 px, a navigation rail from 768 px, a side panel from 1200 px.
- **Mock API:** `frontend/mock/`, a Node server without dependencies, types from the generated `schema.ts`. With it the FE runs without the BE (`npm run start:mock`).
- **Appearance:** the Modrotisk palette as Angular Material tokens in `frontend/src/styles.scss`, the Figtree font. Source of colours and contrast check: `docs/changes/login/design/preview/build-palettes.mjs`.

## CI and the image registry

- **CI:** GitHub Actions, so far for the backend only, on the free tier.
- **Registry:** GitHub Container Registry (`ghcr.io/lpulec/doma-backend`).
- **Image:** the JAR is built on the runner, `backend/Dockerfile` packs it on `eclipse-temurin:27-jre`.

## Doplní se během implementace

The following areas have not been decided yet:

- authentication and authorization,
- artificial intelligence integration (estimate of the shopping cost, nutritional values),
- storing recipe photos,
- deployment, hosting and CI/CD,
- logging and monitoring.
