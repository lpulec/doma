# Doma

An application for the household. Backend (Spring Boot) + frontend (Angular) + PostgreSQL.

## Requirements
- JDK 27
- Node.js (LTS) and npm
- Docker (with Docker Compose)

## Running

### Database
```
docker compose up -d
```
(If the `docker compose` plugin is not installed, use the standalone `docker-compose up -d`.)
PostgreSQL 19 will run on `localhost:5432`, DB/user/password `doma`.

### Backend
```
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```
Outside the `local` and `test` profiles the application does not start without the `DOMA_AUTH_SECRET` variable (at least 32 bytes, the same for all instances), which protects the sign-in cookies, and without `DOMA_GOOGLE_CLIENT_ID` and `DOMA_GOOGLE_CLIENT_SECRET`.
Check: `curl -i localhost:8080/api/health` → `200 OK`.
The DB connection can be overridden with the variables `DOMA_DB_URL`, `DOMA_DB_USER`, `DOMA_DB_PASSWORD`.

### Backend image
```
cd backend && ./mvnw package && docker build -t doma-backend .
```
The Dockerfile only packs the JAR, so build the JAR first.

GitHub Actions (`.github/workflows/backend.yml`) tests the backend and builds the image on every pull request that changes it. A push to `main` also publishes `ghcr.io/lpulec/doma-backend` with the tags `latest` and `sha-<commit>` (`linux/amd64`). It then redeploys the service on render.com through its deploy hook, whose URL is in the repository secret `RENDER_DEPLOY_HOOK_BACKEND`.

`.github/workflows/frontend.yml` lints, tests and builds the frontend on every pull request that changes it. A push to `main` then redeploys the frontend on render.com through the deploy hook in the secret `RENDER_DEPLOY_HOOK_FRONTEND`.

The container listens on port 8080. Set the database with `DOMA_DB_URL`, `DOMA_DB_USER` and `DOMA_DB_PASSWORD`.

The package is private by default. To pull it, sign in with a classic personal access token with `read:packages`: `docker login ghcr.io -u <user>`.

### Frontend
```
cd frontend && npm ci && npm start
```
The application runs on http://localhost:4200, requests to `/api` are proxied to `localhost:8080`.

### Frontend without the backend
```
cd frontend && npm run start:mock
```
The application runs on http://localhost:4300 against a mock server (`frontend/mock/`, port 8081). Neither the backend nor the database is needed.
Every sign-in starts with a fresh copy of the data. After restarting the mock you have to sign in again.

| Account (password `doma`) | Situation |
|---|---|
| `spravce@example.com` | household administrator |
| `clen@example.com` | member without the administrator role |
| `pozvany@example.com` | has a pending invitation |
| `novy@example.com` | without a household, the Google button signs in this account too |
| `chyba@example.com` | loading the household ends with error 500 |

Slow responses: `MOCK_DELAY=1500 npm run start:mock`.

## Tests
- Backend: `cd backend && ./mvnw verify` (integration tests use Testcontainers, Docker must be running).
  With Colima set: `DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock TESTCONTAINERS_RYUK_DISABLED=true`.
- Frontend unit: `cd frontend && npm run lint && npm test`
- Frontend build: `cd frontend && npm run build`
- E2E (Playwright): `cd frontend && npx playwright install chromium && npm run e2e`
  (runs against the mocks, starts `npm run start:mock` if it is not running yet).

## API contract
The source of truth is `docs/openapi/service.yaml`.
- The backend generates the API interface from it during the build (`openapi-generator-maven-plugin`).
- Frontend types: `cd frontend && npm run generate:api` (overwrites `src/app/core/api/schema.ts`, do not edit it by hand).
