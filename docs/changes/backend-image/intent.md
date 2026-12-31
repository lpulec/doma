# Backend image in the registry

GitHub Actions tests the backend, builds its Docker image and pushes it to the GitHub Container Registry (GHCR).

**Scope**
- A workflow that runs the backend tests and builds the JAR on the runner. The Dockerfile only packs the finished JAR.
- A pull request runs the tests and builds the image without pushing it. A push to `main` also pushes it to `ghcr.io/lpulec/doma-backend`.
- The Maven Wrapper is stored in git, so that the build works from a clean checkout.

**Constraints**
- Free tier only: GitHub Free, standard runners, no paid service.
- No secrets in the image or in the repository. The application gets its settings from environment variables at startup.

**Out of scope**
- Deployment and hosting (not decided yet).
- The frontend: its build, tests and image.
- An `arm64` image and deleting old images from the registry.

**How to verify**
- The backend can be built from a clean checkout with `./mvnw verify`.
- The locally built image starts against PostgreSQL and `GET /api/health` returns 200.
- A pull request that changes the backend has a passing check and pushes no image.
- After a merge to `main`, the registry has the image tagged `latest` and `sha-<commit>`.
