# Stav projektu

## Hotovo
- Kostra aplikace (branch `skeleton`): Docker Compose s PostgreSQL 19, backend (Spring Boot 4.2, hexagonální struktura, Flyway, `GET /api/health`), frontend (Angular 22, Material 3, Tailwind 4, app shell s navigací Vaření), testy BE/FE/E2E.

## Otevřené otázky
- Tailwind se do FE importuje přes samostatný `src/tailwind.css` (v `angular.json`), ne ve `styles.scss`: Sass `@import` je deprecated a build by hlásil varování.
- `openapi-typescript` deklaruje peer `typescript ^5`, projekt má TS 6. V `package.json` je kvůli tomu `overrides`.
- V prostředí je `docker-compose` bez pluginu `docker compose`; Testcontainers s Colimou potřebují proměnné z README.
- Zadání říká `spring-boot-starter-web`, ve Spring Boot 4 se jmenuje `spring-boot-starter-webmvc` (použit ten).
- `groupId` je `cz.pulec.doma` podle plánu.
