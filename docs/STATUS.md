# Stav projektu

## Hotovo
- Kostra aplikace (branch `skeleton`): Docker Compose s PostgreSQL 19, backend (Spring Boot 4.2, hexagonální struktura, Flyway, `GET /api/health`), frontend (Angular 22, Material 3, Tailwind 4, app shell s navigací Vaření), testy BE/FE/E2E.

- Backend image (branch `backend-image`): `backend/Dockerfile`, a GitHub Actions workflow that tests the backend and publishes the image to GHCR, the Maven Wrapper stored in git. Verified locally (`./mvnw verify` from a clean copy, the image starts and `/api/health` returns 200). The workflow has not run on GitHub yet: check the pull request run and, after the merge, the tags of the package.

## Otevřené otázky
- Tailwind se do FE importuje přes samostatný `src/tailwind.css` (v `angular.json`), ne ve `styles.scss`: Sass `@import` je deprecated a build by hlásil varování.
- `openapi-typescript` deklaruje peer `typescript ^5`, projekt má TS 6. V `package.json` je kvůli tomu `overrides`.
- V prostředí je `docker-compose` bez pluginu `docker compose`; Testcontainers s Colimou potřebují proměnné z README.
- Zadání říká `spring-boot-starter-web`, ve Spring Boot 4 se jmenuje `spring-boot-starter-webmvc` (použit ten).
- `groupId` je `cz.pulec.doma` podle plánu.
- Java 27 support ends in March 2027: change the version in `pom.xml`, `backend/Dockerfile` and the workflow together.
- Flyway warns that PostgreSQL 19 is newer than the latest version it has been verified with (18).
- GHCR is free for now. A private repository has about 2,000 Actions minutes a month.
