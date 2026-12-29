# Doma: specifikace (aktuální stav)

Aplikace je zatím kostra bez business logiky.

## Frontend
- App shell s navigací. Jediná položka je **Vaření** (ikona `restaurant`), ve výchozím stavu vybraná (`/` přesměruje na `/vareni`).
- Stránka Vaření je prázdná, obsahuje jen nadpis „Vaření“.
- Navigace je responzivní: na mobilu (pod 768 px) spodní lišta, na desktopu (od 768 px) navigation rail vlevo.
- Světlý i tmavý režim podle systému, jazyk čeština.

## Backend
- `GET /api/health` vrací `200 OK` bez těla, pokud aplikace běží. Kontrakt je v `docs/openapi/service.yaml`.
- Databáze je připojená přes Flyway (zatím prázdná migrace `V1__init.sql`).
