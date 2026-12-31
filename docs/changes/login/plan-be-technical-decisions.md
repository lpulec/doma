# BE plan: Technical decisions

Technical decisions for implementing the rules in [household-members-sign-in.md](household-members-sign-in.md). "Rules" below always means the rules in that file. The other inputs are the API contract in [service.yaml](../../openapi/service.yaml) (paths, schemas, error codes) and the coding rules in [STANDARDS_BACKEND.md](../../STANDARDS_BACKEND.md). Together they replace `plan-be.md`.

## Resolved decisions and scope

- **E-mail change at Google:** both the account and the member list take over the new e-mail, without a new invitation. If another member of the household already has that e-mail, only the account takes it over and both entries stay in the list. From then on the user sees invitations for the new e-mail.
- **Other invitations:** they stay pending after one is accepted.
- **Out of scope:** the only administrator leaving or deleting a household. Whoever creates one by mistake must first gain another administrator, otherwise a manual change in the database is needed.
- **Out of scope:** membership in several households and a member who is not an administrator leaving on their own.

## Sign-in token

- **Transport:** a signed JWT in the `DOMA_AUTH` cookie: `HttpOnly`, `SameSite=Lax`, `Path=/`, `Max-Age` of 7 days, and `Secure` outside the `local` and `test` profiles. The token is never sent in a response body and the `Authorization` header is not supported.
- **Content:** the user ID, the time of issue and the expiry. No e-mail, role or household, these are read from the database on every request.
- **Signature:** HS256 with the `DOMA_AUTH_SECRET` key (at least 32 bytes), shared by all instances. The application does not start without it outside the `local` and `test` profiles. Use the JWT library that comes with the OAuth2 client.
- **Validity:** 7 days. A valid token older than 1 day is replaced by a new one on a request, except on sign-out.
- **Reading:** a custom filter takes the JWT from the cookie. Do not use `oauth2ResourceServer()`, it skips the CSRF check for requests with a bearer token, and a cookie needs that check.
- **Invalid token:** a missing, expired or altered token, or one of a user who does not exist, means the user is not signed in.
- **Sign-out:** only deletes the cookie. The server cannot invalidate a token, so a copied one stays usable until it expires and can be renewed. Removing a member still ends their access to the household immediately.

## Security

- **Stateless:** `SessionCreationPolicy.STATELESS`, request cache disabled, no `HttpSession`, no in-memory cache of users or memberships.
- **Protected paths:** everything under `/api` except `/health` and `/auth/**`. A user who is not signed in gets `401` as a ProblemDetail, not a redirect.
- **CSRF:** the SPA mode of Spring Security with the `XSRF-TOKEN` cookie (readable by JavaScript) and the `X-XSRF-TOKEN` header. It applies to every POST, PUT and DELETE, including sign-in and sign-out. A missing or wrong token returns `403`.

## Sign-in methods

- **Password:** `doma.auth.test-users` (e-mail and bcrypt hash) in `application-local.yaml`. The controller and the list exist only in the `local` and `test` profiles. The account is looked up by e-mail and created if it does not exist. The password for local development is in the README.
- **Google configuration:** `DOMA_GOOGLE_CLIENT_ID` and `DOMA_GOOGLE_CLIENT_SECRET`. Without them the `GOOGLE` method is not offered in the `local` and `test` profiles, elsewhere the application does not start.
- **Google sign-in in progress:** `state`, `nonce` and PKCE, which Spring keeps in the session by default, are stored in an encrypted HttpOnly cookie valid for 5 minutes through a custom `AuthorizationRequestRepository`. The encryption key is derived from `DOMA_AUTH_SECRET`, so that any instance can finish the sign-in.
- **Failed Google sign-in:** the callback is a page load of the browser, not a call from the FE, so it ends with a redirect and not with `401`. The FE address is not in the code, it is the setting `doma.auth.google-failure-url` (default `/prihlaseni?chyba=google`).
- **Google account:** looked up only by `google_subject`, otherwise created. An unverified e-mail (`email_verified`) or an e-mail that already belongs to another account is rejected.
- **Google e-mail:** every Google sign-in compares the e-mail with the account and with the member entry linked to it, and updates what differs. The member entry is skipped when another member of the household has that e-mail. Comparing on every sign-in is what lets the entry catch up after the duplicate is removed.
- Signing in never adds the user to a household. A member entry is linked to an account only by creating a household or accepting an invitation.

## Database

Migrations `V2__household.sql` (`app_user`), `V3__household_members.sql` (`household`, `member`), `V4__household_version.sql` (`household.version`) and `V5__member_version.sql` (`member.version`):

| Table | Columns | Constraints |
|---|---|---|
| `app_user` | `id`, `email`, `google_subject` | unique `email`, unique `google_subject` |
| `household` | `id`, `name`, `version` | |
| `member` | `id`, `household_id`, `user_id`, `name`, `type`, `role`, `email`, `access`, `version` | unique `(household_id, email)`, unique `user_id`, `user_id` filled in exactly for `ACCEPTED`, a child must not be `ADMIN`, an adult must have an `email` |

- E-mails are stored in lower case. IDs are random UUIDs created in the application.
- The invitation ID in the API is the ID of the member entry.

## Domain and application layer

- **Domain:** the `Household` aggregate with its members guards the household rules. A broken rule is a domain exception that matches an error code in the contract.
- **Access:** every use case on a household receives the user ID and `householdId` and verifies the membership in the database. The administrator role is verified in the application layer, not only in the controller.
- **Separation of data:** queries for members always filter by `householdId`, never by `memberId` alone.
- **Concurrency:** no locks. Only changed rows are written, so changes to different members do not affect each other. Two versions guard the rest:
  - A version on the member row (`@Version`) refuses the later of two simultaneous changes to the same member, including the e-mail update at sign-in. The refusal has the code `CONCURRENT_CHANGE` (409); trying again works. It does not cover a form opened before someone else's change, because the request does not say which version it is based on.
  - A version on the household is increased only by changes that take away an administrator, so that two simultaneous ones cannot leave the household without any. The later one is refused with `LAST_ADMIN`, even if a third administrator would remain; trying again works.
- **Uniqueness violations:** `(household_id, email)` becomes `EMAIL_ALREADY_USED` and `member.user_id` becomes `ALREADY_IN_HOUSEHOLD`.
- **REST:** controllers implement the generated interfaces and only delegate to use cases. `@RestControllerAdvice` converts domain exceptions and validation errors to ProblemDetail with `code` and `errors`. Empty optional fields are omitted (`spring.jackson.default-property-inclusion=non_null`).

## Dependencies

`spring-boot-starter-security`, `spring-boot-starter-security-oauth2-client`, their test counterparts, and MapStruct with its annotation processor. Verify names and versions during implementation.

## Done when

- Unit tests cover every household rule.
- Integration tests with Testcontainers use three users (administrator A, member A, administrator B) and cover every rule, including the concurrent removal of the last two administrators.
- Integration tests also cover the technical decisions:
  - a request without a CSRF token returns `403`, even with a valid sign-in,
  - an expired or altered token returns `401`, and so does a valid token sent only in the `Authorization` header,
  - a token older than 1 day is renewed, a newer one is not,
  - no response sets `JSESSIONID`,
  - a token from one instance works in another one with the same key, including finishing the Google sign-in,
  - outside the `local` and `test` profiles `POST /auth/login` returns `404` and the `PASSWORD` method is not offered.
- `./mvnw verify` passes and sign-in and member management work through `curl` with the `local` profile.
- `docs/spec.md`, `docs/TECH_STACK.md`, `docs/STATUS.md` and `README.md` (`local` profile, test account, Google setup, `DOMA_AUTH_SECRET`) are up to date.
