# Plán: 1. Kostra aplikace

Zadání: [intent.md](intent.md). Bez business logiky.

## Rozhodnutí

| Téma | Volba |
|---|---|
| Java package / groupId | `cz.pulec.doma`, artifactId `doma-backend` |
| OpenAPI | contract-first: ručně psaný `docs/openapi/service.yaml`. BE z něj generuje API interface (`openapi-generator-maven-plugin`), FE generuje TS typy (`openapi-typescript`, nová dev závislost, schválená) |
| DB v BE testech | Testcontainers (`@ServiceConnection`, image `postgres:19`) |
| Docker Compose | jen PostgreSQL. BE a FE se spouští lokálně (`./mvnw spring-boot:run`, `ng serve`) |
| FE → BE v dev | `proxy.conf.json`: `/api` → `http://localhost:8080` |
| Navigace | mobil: spodní lišta. Desktop (≥ 768 px, Tailwind `md`): navigation rail (M3) |
| E2E | Playwright, jeden test na mobilním a desktopovém viewportu |
| Prostředí | JDK 27 a Docker si doinstaluje uživatel. Plán počítá s tím, že jsou k dispozici |

## Kroky

### 1. Docker Compose
- Zkontroluj že je `docker` nainstalovaný
- `docker-compose.yml` v kořeni: služba `postgres` (`postgres:19`), DB/uživatel/heslo `doma`, port `5432`, pojmenovaný volume, healthcheck (`pg_isready`).

### 2. Backend: projekt
- zkontroluj že je `java` nainstalovaná
- `backend/`: Maven projekt se `spring-boot-starter-parent` 4.2.x, `<java.version>27</java.version>`, Maven Wrapper (`mvn wrapper:wrapper`).
- Závislosti: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `postgresql`, `flyway-core` + `flyway-database-postgresql`, `spring-boot-starter-validation`. Testy: `spring-boot-starter-test`, `spring-boot-testcontainers`, `testcontainers-postgresql`.
- MapStruct se zatím nepřidává (není co mapovat), přijde s první entitou.
- `application.yaml`: datasource z env proměnných s výchozími hodnotami pro lokální compose, `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`.

### 3. Backend: hexagonální struktura
Package `cz.pulec.doma`:
```
DomaApplication.java
application/ports/in/   (prázdné, package-info.java)
application/ports/out/  (prázdné, package-info.java)
application/service/    (prázdné, package-info.java)
domain/model/           (prázdné, package-info.java)
domain/service/         (prázdné, package-info.java)
adapters/in/web/        HealthController.java   # implementuje generovaný HealthApi
adapters/out/           (prázdné, package-info.java)
```
- Health je triviální technický endpoint bez business logiky, proto bez use case, service a domain modelu. `HealthController` rovnou vrací `200 OK` (bez těla), pokud aplikace běží.
- Použití use case portu a domain vrstvy začne s první skutečnou funkcí.

### 4. Flyway
- `src/main/resources/db/migration/V1__init.sql`: prázdná migrace (jen komentář).

### 5. OpenAPI kontrakt
- `docs/openapi/service.yaml` (OpenAPI 3.1): server `/api`, `GET /health` → `200` bez těla (aplikace je zdravá a připravená). Žádná další schémata ani chybové odpovědi.
- BE: `openapi-generator-maven-plugin` (generátor `spring`, `interfaceOnly=true`, `useSpringBoot3`/jakarta, výstup do `target/generated-sources`). Package `cz.pulec.doma.adapters.in.web.api` a `...api.model`.
- `server.servlet` bez context-path. Prefix `/api` je v cestách generovaných interface (přes `servers` ve spec nebo `@RequestMapping("/api")` na controlleru, ověřit při implementaci).

### 6. Backend: testy
- Unit testy zatím ne.
- `HealthControllerIT` (`@SpringBootTest` + MockMvc / `RestTestClient`, Testcontainers): `GET /api/health` vrací 200. Zároveň ověří, že kontext naběhne s Flyway a `ddl-auto=validate`.
- `./mvnw verify` projde.

### 7. Frontend: projekt
- `ng new frontend` (Angular 22, standalone, zoneless, SCSS, routing, prefix `doma`, strict).
- `ng add @angular/material` (M3 téma s vlastními tokeny, světlý i tmavý režim přes `color-scheme`, Material Symbols).
- Tailwind 4 (`tailwindcss`, `@tailwindcss/postcss`, `.postcssrc.json`, `@import "tailwindcss"` ve `styles.scss`).
- `ng add angular-eslint`, Prettier (`.prettierrc`), Vitest jako výchozí test runner.
- Lokalizace `cs`: `registerLocaleData(localeCs)`, `{ provide: LOCALE_ID, useValue: 'cs' }`, `<html lang="cs">`.
- `proxy.conf.json` pro `/api`, napojený v `angular.json` (`serve.options.proxyConfig`).
- `provideHttpClient(withFetch())`. Základní adresa `/api` jako konstanta v `core/`.

### 8. Frontend: generované typy
- `openapi-typescript` jako devDependency, npm skript `generate:api` → `src/app/core/api/schema.ts` (generovaný, neupravovat, vyřazený z lintu a Prettieru).

### 9. Frontend: app shell a navigace
```
src/app/
  app.ts / app.routes.ts / app.config.ts
  core/layout/shell.ts            # layout: rail / spodní lišta + <router-outlet>
  core/layout/nav-items.ts        # definice položek (zatím jen Vaření)
  features/cooking/cooking.routes.ts
  features/cooking/pages/cooking-home.ts   # prázdná stránka s nadpisem „Vaření“
```
- Routy: `''` → redirect na `vareni`, `vareni` → lazy `cooking.routes.ts`. Nadpis stránky (title) česky.
- Navigace: `<nav>` s `routerLink` + `routerLinkActive` (`aria-current="page"`). Položka Vaření: ikona `restaurant`, popisek „Vaření“, dotyková plocha ≥ 44 × 44 px.
- Responzivita čistě přes Tailwind: pod `md` spodní lišta fixní dole, od `md` navigation rail vlevo. Barvy a zaoblení přes Material tokeny (`--mat-sys-*`).
- Health endpoint FE nevolá (není v zadání).

### 10. Frontend: testy
- Vitest: `Shell` vykreslí navigaci s položkou Vaření; po startu na `/` je aktivní Vaření (router testing).
- Playwright (`npm init playwright`): `e2e/navigation.spec.ts` na viewportu 390×844 (nav dole) a 1280×800 (nav vlevo), ověří vybranou položku Vaření.
- `ng lint`, `ng test --watch=false`, `ng build` bez chyb a varování.

### 11. Dokumentace
- Kořenový `README.md`: požadavky (JDK 27, Node LTS, Docker), spuštění DB (`docker compose up -d`), BE (`cd backend && ./mvnw spring-boot:run`), FE (`cd frontend && npm ci && npm start`), testy BE/FE/E2E, regenerace API typů.
- `docs/spec.md`: popis aktuálního stavu (app shell, navigace Vaření, health endpoint).
- `docs/TECH_STACK.md`: doplnit rozhodnutí (Flyway, contract-first OpenAPI, openapi-typescript, Testcontainers, Playwright).
- `docs/STATUS.md`: založit (zatím neexistuje) se stavem a otevřenými otázkami.

### 12. Ověření
- `docker compose up -d`, `./mvnw verify`, `./mvnw spring-boot:run` a `curl localhost:8080/api/health` → 200.
- `npm run lint && npm test && npm run build && npx playwright test`.
- Spustit FE (`npm start`), otevřít v prohlížeči a zkontrolovat navigaci na mobilní i desktopové šířce.

## Otevřené body
- `docs/IMPROVE.md`, na který odkazuje `AGENTS.md`, neexistuje. Po dokončení tasku nebude podle čeho harness vylepšit.
- Přesné verze (Angular 22.x, Spring Boot 4.2.x, openapi-generator s podporou Boot 4) se ověří při implementaci.
