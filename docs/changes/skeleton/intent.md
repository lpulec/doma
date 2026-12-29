## 1. Kostra aplikace

Malý task na ověření workflow. Neobsahuje žádnou business logiku.

**Rozsah**
- `backend/`: Spring Boot 4.2, Java 27, Maven Wrapper, adresářová struktura podle hexagonální architektury (`application/`, `domain/`, `adapters/`).
- PostgreSQL 19 v Dockeru (`docker-compose.yml`), Flyway s první prázdnou migrací, `ddl-auto=validate`.
- Endpoint `GET /api/health` popsaný v `docs/openapi/service.yaml`.
- `frontend/`: Angular 22 (standalone, zoneless), Angular Material, Tailwind 4, lokalizace `cs`.
- App shell s navigací: jediná položka **Vaření**, vybraná ve výchozím stavu, s prázdnou stránkou.
- Návod ke spuštění (README nebo `docs/`).

**Jak ověřit**
- `docker compose up`, BE a FE jdou spustit podle návodu.
- `GET /api/health` vrací OK.
- FE zobrazí navigaci s vybraným Vařením, na mobilu dole a na desktopu bokem.
- Projde build a testy BE i FE.