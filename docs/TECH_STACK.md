# Doma: technologický stack

Dokument popisuje základní technologie aplikace Doma. 

## Přehled

| Vrstva | Technologie | Verze |
|---|---|---|
| Frontend | Angular | 22.x (nejnovější minor) |
| UI komponenty | Angular Material + Angular CDK | 22.x (shodná s Angularem) |
| Styly | Tailwind CSS | 4.x |
| Backend | Java | 27 |
| Backend framework | Spring Boot | 4.2.x |
| Build backendu | Maven | 3.9+ (min. 3.6.3) |
| Databáze | PostgreSQL | 19 |

## Frontend

### Angular 22

- Nejnovější stabilní major verze. Angular přešel na roční cyklus, další major (v23) se očekává kolem června 2027. Verze 22 má aktivní podporu do června 2027 a LTS do června 2028.
- Aplikace se zakládá přes Angular CLI (`ng new`) s výchozím nastavením verze 22.
- **Standalone komponenty**, žádné NgModules.
- **Signály** jako základ stavu a reaktivity. Bez zone.js (zoneless) a s OnPush, což je ve verzi 22 výchozí.
- **Signal Forms** pro formuláře (recept, jídelníček, nastavení domácnosti).
- **`httpResource` / `resource()`** pro načítání dat z API, `HttpClient` nad Fetch API.
- Nová syntaxe šablon (`@if`, `@for`, `@defer`) a lazy loading rout po oblastech (Vaření, později další).
- Stav napříč obrazovkami: signálové služby. Pokud bude stav složitější, lze doplnit NgRx SignalStore.

### Design a UI

Cílem je moderní, čistý vzhled, který funguje hlavně na mobilu (nákup v obchodě) a dobře i na desktopu.

- **Angular Material (Material 3)** pro hotové přístupné komponenty: navigace, dialogy, formulářové prvky, seznamy, date picker, snackbar. Téma se nastaví přes design tokeny (barvy, typografie, zaoblení), včetně světlého a tmavého režimu.
- **Angular CDK** pro vlastní interaktivní prvky, například přetahování jídel v jídelníčku.
- **Tailwind CSS 4** pro layout, mezery a responzivitu. Komponenty zůstávají z Material, Tailwind řeší rozvržení stránek.
- **Mobile-first**: spodní navigace na mobilu, boční na desktopu. Velké dotykové plochy pro odškrtávání v obchodě.
- Ikony: Material Symbols.
- Lokalizace: čeština (`cs`) pro datumy, čísla a měnu (Kč).

### Offline a PWA

Zadání požaduje, aby nákupní seznam fungoval v obchodě i bez signálu.

- Aplikace bude **PWA** (`@angular/service-worker`): instalace na plochu telefonu a cache aplikace.
- Data nákupního seznamu se ukládají lokálně do **IndexedDB** a změny (odškrtnutí) se po obnovení spojení synchronizují na server.

### Nástroje frontendu

- Node.js v LTS verzi podle tabulky kompatibility Angularu 22, správce balíčků npm.
- Build: Angular CLI (esbuild / Vite).
- Unit testy: **Vitest** (výchozí test runner Angular CLI).
- E2E testy: **Playwright**.
- Kvalita kódu: **angular-eslint** a **Prettier**, TypeScript ve strict režimu.

## Backend

### Java 27

- Aktuální vydání JDK (GA 15. 9. 2026). Využívají se moderní jazykové prvky: records, sealed types, pattern matching, virtuální vlákna.
- Preview funkce se v produkčním kódu nepoužívají.
- Poznámka: Java 27 není LTS a podpora skončí vydáním JDK 28 (březen 2027). Počítá se proto s průběžným přechodem na další verzi, případně s návratem na LTS (Java 25), pokud by to bylo potřeba.

### Spring Boot 4.2

- Nejnovější stabilní verze (4.2.0 vydána 19. 11. 2026), postavená na Spring Framework 7.1. Oficiálně podporuje Javu 17 až 27.
- Verze závislostí se řídí BOM Spring Bootu (`spring-boot-starter-parent`).
- REST API nad Spring MVC, HTTP klient `RestClient` (`RestTemplate` je ve 4.2 deprecated).
- Přístup k databázi: Spring Data JPA (Hibernate) a ovladač PostgreSQL.

### Maven

- Build přes Maven s **Maven Wrapperem** (`mvnw`), aby všichni používali stejnou verzi.
- `maven-compiler-plugin` s `<release>27</release>`.
- Spuštění a balení přes `spring-boot-maven-plugin` (spustitelný JAR, případně OCI image přes Buildpacks).

## Databáze

### PostgreSQL 19

- Nejnovější stabilní major verze (vydána 19. 11. 2026).
- Jedna databáze pro celou aplikaci. Data jsou oddělena podle domácnosti (každý záznam patří ke konkrétní domácnosti).
- Pro lokální vývoj a testy běží PostgreSQL v kontejneru (Docker).

## Struktura repozitáře

```
doma/
├── backend/    # Spring Boot aplikace (Maven)
├── frontend/   # Angular aplikace
└── docs/       # zadání a technická dokumentace
```

## Rozhodnutí z kostry aplikace

- **Migrace DB:** Flyway (`src/main/resources/db/migration`), `ddl-auto=validate`.
- **API:** contract-first, ručně psaný `docs/openapi/service.yaml` (OpenAPI 3.1). Backend z něj generuje API interface (`openapi-generator-maven-plugin`, `interfaceOnly`), frontend TypeScript typy (`openapi-typescript`, skript `npm run generate:api`).
- **Testy backendu:** integrační testy (`*IT`, maven-failsafe) s Testcontainers (`postgres:19`).
- **E2E:** Playwright, mobilní a desktopový viewport.
- **Lokální vývoj:** Docker Compose spouští jen PostgreSQL, BE a FE běží lokálně. Dev proxy `/api` → `localhost:8080`.
- **Navigace:** spodní lišta pod 768 px, navigation rail od 768 px (Tailwind `md`).

## CI and the image registry

- **CI:** GitHub Actions, so far for the backend only, on the free tier.
- **Registry:** GitHub Container Registry (`ghcr.io/lpulec/doma-backend`).
- **Image:** the JAR is built on the runner, `backend/Dockerfile` packs it on `eclipse-temurin:27-jre`.

## Doplní se během implementace

Následující oblasti zatím nejsou rozhodnuté:

- přihlašování a autorizace,
- integrace umělé inteligence (odhad ceny nákupu, nutriční hodnoty),
- ukládání fotografií receptů,
- nasazení a hosting,
- logování a monitoring.
