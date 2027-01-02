# Project status

## Done
- Application skeleton (branch `skeleton`): Docker Compose with PostgreSQL 19, backend (Spring Boot 4.2, hexagonal structure, Flyway, `GET /api/health`), frontend (Angular 22, Material 3, Tailwind 4, app shell with the Vaření navigation), BE/FE/E2E tests.

## In progress
- Meal plans and shopping lists (branch `shopping-list`): `intent.md` is confirmed, the API contract is done, `plan-fe.md` is implemented against mocks and waits for the user's review. The BE is implemented: every rule of `plan-be.md` and the technical tests of `plan-be-technical-decisions.md`, `./mvnw verify` passes. Nothing of the BE is committed. Remaining: review, and "How to verify" in `intent.md` against the real BE.
- The BE has no endpoint for signing out (`POST` logout of the contract) and none for the sign-in with e-mail and password.
- The backend workflow redeploys the service on Render after publishing the image (branch `recipe`). It needs the repository secret `RENDER_DEPLOY_HOOK` and has not run yet. The new frontend workflow does the same for the frontend with `RENDER_DEPLOY_HOOK_FRONTEND`, it has not run yet either.
- Sign-in page: explanatory texts added (branch `recipe`). Sign-in with Facebook is planned for the future, so the texts do not name Google as the only option.
- Recipes (branch `recipe`): the API contract is confirmed and the FE is done against mocks (`plan-fe.md`). In the BE the first rule of `plan-be.md` is done (adding, listing and viewing, access), the second rule (other households) is done too, the third rule (who may edit and delete) is done too, as is the fourth (recipes of a removed member stay), the fifth rule (current name of the author) is done too, the sixth rule (required details) is done too, the seventh rule (amount and unit of an ingredient) is done too, the eighth rule (labels) is done too, the ninth rule (rating) is done too, the tenth rule (sorting) is done too, the eleventh rule (pages) is done too, the twelfth and last rule (deleting) is done too, its acceptance test passed without new production code. All endpoints of the contract are implemented. Not tested: deleting a recipe while someone else is saving it probably ends with a server error instead of `409`. Afterwards go through "How to verify" in `intent.md` against the real BE.

## Otevřené otázky
- Tailwind se do FE importuje přes samostatný `src/tailwind.css` (v `angular.json`), ne ve `styles.scss`: Sass `@import` je deprecated a build by hlásil varování.
- `openapi-typescript` deklaruje peer `typescript ^5`, projekt má TS 6. V `package.json` je kvůli tomu `overrides`.
- V prostředí je `docker-compose` bez pluginu `docker compose`; Testcontainers s Colimou potřebují proměnné z README.
- Zadání říká `spring-boot-starter-web`, ve Spring Boot 4 se jmenuje `spring-boot-starter-webmvc` (použit ten).
- `groupId` je `cz.pulec.doma` podle plánu.
- Java 27 support ends in March 2027: change the version in `pom.xml`, `backend/Dockerfile` and the workflow together.
- Flyway warns that PostgreSQL 19 is newer than the latest version it has been verified with (18).
- GHCR is free for now. A private repository has about 2,000 Actions minutes a month.
## Open questions
- The initial FE bundle is 488 kB, the build warning is set to 500 kB. Another library in the initial bundle will require splitting it or adjusting the limit.
- Fonts are loaded from Google Fonts. For the offline mode (task 9) they will have to be bundled with the application.
- Tailwind is imported into the FE through a separate `src/tailwind.css` (in `angular.json`), not in `styles.scss`: Sass `@import` is deprecated and the build would report a warning.
- `openapi-typescript` declares the peer `typescript ^5`, the project has TS 6. That is why `package.json` contains `overrides`.
- The environment has `docker-compose` without the `docker compose` plugin; Testcontainers with Colima need the variables from the README.
- The assignment says `spring-boot-starter-web`, in Spring Boot 4 it is called `spring-boot-starter-webmvc` (the latter is used).
- `groupId` is `cz.pulec.doma` according to the plan.
