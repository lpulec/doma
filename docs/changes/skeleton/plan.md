# Plan: 1. Application skeleton

Assignment: [intent.md](intent.md). No business logic.

## Decisions

| Topic | Choice |
|---|---|
| Java package / groupId | `cz.pulec.doma`, artifactId `doma-backend` |
| OpenAPI | contract-first: a hand-written `docs/openapi/service.yaml`. The BE generates the API interface from it (`openapi-generator-maven-plugin`), the FE generates TS types (`openapi-typescript`, a new dev dependency, approved) |
| DB in BE tests | Testcontainers (`@ServiceConnection`, image `postgres:19`) |
| Docker Compose | PostgreSQL only. The BE and FE are started locally (`./mvnw spring-boot:run`, `ng serve`) |
| FE → BE in dev | `proxy.conf.json`: `/api` → `http://localhost:8080` |
| Navigation | mobile: bottom bar. Desktop (≥ 768 px, Tailwind `md`): navigation rail (M3) |
| E2E | Playwright, one test on a mobile and a desktop viewport |
| Environment | The user installs JDK 27 and Docker. The plan assumes they are available |

## Steps

### 1. Docker Compose
- Check that `docker` is installed
- `docker-compose.yml` in the root: service `postgres` (`postgres:19`), DB/user/password `doma`, port `5432`, a named volume, a healthcheck (`pg_isready`).

### 2. Backend: project
- check that `java` is installed
- `backend/`: a Maven project with `spring-boot-starter-parent` 4.2.x, `<java.version>27</java.version>`, Maven Wrapper (`mvn wrapper:wrapper`).
- Dependencies: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `postgresql`, `flyway-core` + `flyway-database-postgresql`, `spring-boot-starter-validation`. Tests: `spring-boot-starter-test`, `spring-boot-testcontainers`, `testcontainers-postgresql`.
- MapStruct is not added yet (there is nothing to map), it comes with the first entity.
- `application.yaml`: datasource from env variables with default values for the local compose, `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`.

### 3. Backend: hexagonal structure
Package `cz.pulec.doma`:
```
DomaApplication.java
application/ports/in/   (empty, package-info.java)
application/ports/out/  (empty, package-info.java)
application/service/    (empty, package-info.java)
domain/model/           (empty, package-info.java)
domain/service/         (empty, package-info.java)
adapters/in/web/        HealthController.java   # implements the generated HealthApi
adapters/out/           (empty, package-info.java)
```
- Health is a trivial technical endpoint without business logic, hence no use case, service or domain model. `HealthController` directly returns `200 OK` (without a body) when the application is running.
- Use of the use case port and the domain layer starts with the first real feature.

### 4. Flyway
- `src/main/resources/db/migration/V1__init.sql`: an empty migration (only a comment).

### 5. OpenAPI contract
- `docs/openapi/service.yaml` (OpenAPI 3.1): server `/api`, `GET /health` → `200` without a body (the application is healthy and ready). No other schemas or error responses.
- BE: `openapi-generator-maven-plugin` (generator `spring`, `interfaceOnly=true`, `useSpringBoot3`/jakarta, output to `target/generated-sources`). Packages `cz.pulec.doma.adapters.in.web.api` and `...api.model`.
- `server.servlet` without a context-path. The `/api` prefix is in the paths of the generated interfaces (through `servers` in the spec or `@RequestMapping("/api")` on the controller, verify during implementation).

### 6. Backend: tests
- No unit tests yet.
- `HealthControllerIT` (`@SpringBootTest` + MockMvc / `RestTestClient`, Testcontainers): `GET /api/health` returns 200. It also verifies that the context starts with Flyway and `ddl-auto=validate`.
- `./mvnw verify` passes.

### 7. Frontend: project
- `ng new frontend` (Angular 22, standalone, zoneless, SCSS, routing, prefix `doma`, strict).
- `ng add @angular/material` (M3 theme with custom tokens, light and dark mode through `color-scheme`, Material Symbols).
- Tailwind 4 (`tailwindcss`, `@tailwindcss/postcss`, `.postcssrc.json`, `@import "tailwindcss"` in `styles.scss`).
- `ng add angular-eslint`, Prettier (`.prettierrc`), Vitest as the default test runner.
- `cs` localization: `registerLocaleData(localeCs)`, `{ provide: LOCALE_ID, useValue: 'cs' }`, `<html lang="cs">`.
- `proxy.conf.json` for `/api`, wired in `angular.json` (`serve.options.proxyConfig`).
- `provideHttpClient(withFetch())`. The base address `/api` as a constant in `core/`.

### 8. Frontend: generated types
- `openapi-typescript` as a devDependency, npm script `generate:api` → `src/app/core/api/schema.ts` (generated, not to be edited, excluded from lint and Prettier).

### 9. Frontend: app shell and navigation
```
src/app/
  app.ts / app.routes.ts / app.config.ts
  core/layout/shell.ts            # layout: rail / bottom bar + <router-outlet>
  core/layout/nav-items.ts        # item definitions (only Vaření for now)
  features/cooking/cooking.routes.ts
  features/cooking/pages/cooking-home.ts   # empty page with the heading „Vaření“
```
- Routes: `''` → redirect to `vareni`, `vareni` → lazy `cooking.routes.ts`. The page title is in Czech.
- Navigation: `<nav>` with `routerLink` + `routerLinkActive` (`aria-current="page"`). The Vaření item: icon `restaurant`, label „Vaření“, touch target ≥ 44 × 44 px.
- Responsiveness purely through Tailwind: below `md` a bottom bar fixed at the bottom, from `md` a navigation rail on the left. Colours and rounding through Material tokens (`--mat-sys-*`).
- The FE does not call the health endpoint (it is not in the assignment).

### 10. Frontend: tests
- Vitest: `Shell` renders the navigation with the Vaření item; after starting at `/`, Vaření is active (router testing).
- Playwright (`npm init playwright`): `e2e/navigation.spec.ts` on the viewports 390×844 (nav at the bottom) and 1280×800 (nav on the left), verifies the selected Vaření item.
- `ng lint`, `ng test --watch=false`, `ng build` without errors and warnings.

### 11. Documentation
- Root `README.md`: requirements (JDK 27, Node LTS, Docker), starting the DB (`docker compose up -d`), BE (`cd backend && ./mvnw spring-boot:run`), FE (`cd frontend && npm ci && npm start`), BE/FE/E2E tests, regenerating the API types.
- `docs/spec.md`: a description of the current state (app shell, Vaření navigation, health endpoint).
- `docs/TECH_STACK.md`: add the decisions (Flyway, contract-first OpenAPI, openapi-typescript, Testcontainers, Playwright).
- `docs/STATUS.md`: create it (it does not exist yet) with the status and open questions.

### 12. Verification
- `docker compose up -d`, `./mvnw verify`, `./mvnw spring-boot:run` and `curl localhost:8080/api/health` → 200.
- `npm run lint && npm test && npm run build && npx playwright test`.
- Start the FE (`npm start`), open it in the browser and check the navigation at mobile and desktop widths.

## Open points
- `docs/IMPROVE.md`, which `AGENTS.md` refers to, does not exist. After finishing the task there will be nothing to improve the harness by.
- The exact versions (Angular 22.x, Spring Boot 4.2.x, openapi-generator with Boot 4 support) will be verified during implementation.
