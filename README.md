# Doma

Aplikace pro domácnost. Backend (Spring Boot) + frontend (Angular) + PostgreSQL.

## Požadavky
- JDK 27
- Node.js (LTS) a npm
- Docker (s Docker Compose)

## Spuštění

### Databáze
```
docker compose up -d
```
(Pokud není nainstalovaný plugin `docker compose`, použij samostatný `docker-compose up -d`.)
PostgreSQL 19 poběží na `localhost:5432`, DB/uživatel/heslo `doma`.

### Backend
```
cd backend && ./mvnw spring-boot:run
```
Kontrola: `curl -i localhost:8080/api/health` → `200 OK`.
Připojení k DB jde přepsat proměnnými `DOMA_DB_URL`, `DOMA_DB_USER`, `DOMA_DB_PASSWORD`.

### Backend image
```
cd backend && ./mvnw package && docker build -t doma-backend .
```
The Dockerfile only packs the JAR, so build the JAR first.

GitHub Actions (`.github/workflows/backend.yml`) tests the backend and builds the image on every pull request that changes it. A push to `main` also publishes `ghcr.io/lpulec/doma-backend` with the tags `latest` and `sha-<commit>` (`linux/amd64`).

The container listens on port 8080. Set the database with `DOMA_DB_URL`, `DOMA_DB_USER` and `DOMA_DB_PASSWORD`.

The package is private by default. To pull it, sign in with a classic personal access token with `read:packages`: `docker login ghcr.io -u <user>`.

### Frontend
```
cd frontend && npm ci && npm start
```
Aplikace běží na http://localhost:4200, požadavky na `/api` se proxují na `localhost:8080`.

## Testy
- Backend: `cd backend && ./mvnw verify` (integrační testy používají Testcontainers, Docker musí běžet).
  S Colimou nastav: `DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock TESTCONTAINERS_RYUK_DISABLED=true`.
- Frontend unit: `cd frontend && npm run lint && npm test`
- Frontend build: `cd frontend && npm run build`
- E2E (Playwright): `cd frontend && npx playwright install chromium && npm run e2e`
  (spustí `npm start`, pokud ještě neběží).

## API kontrakt
Zdrojem pravdy je `docs/openapi/service.yaml`.
- Backend z něj generuje API interface při buildu (`openapi-generator-maven-plugin`).
- Frontend typy: `cd frontend && npm run generate:api` (přepíše `src/app/core/api/schema.ts`, neupravovat ručně).
