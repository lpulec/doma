# BE plan: Household, members and sign-in

**Status: not started.** The input is [service.yaml](../../openapi/service.yaml) from [plan-api.md](plan-api.md). The FE is not needed, everything is verified by tests and `curl`.

Common decisions and order: [plan.md](plan.md). Assignment: [intent.md](intent.md).

## Step 8: Database and dependencies

- Add the dependencies from the decision table, MapStruct as an annotation processor.
- `V2__household.sql`:

| Table | Columns | Constraints |
|---|---|---|
| `app_user` | `id`, `email`, `google_subject` | `email` and `google_subject` unique |
| `household` | `id`, `name` | |
| `member` | `id`, `household_id`, `user_id`, `name`, `type`, `role`, `email`, `access` | unique `(household_id, email)` and `user_id`, `user_id` filled in exactly for `ACCEPTED`, a child must not be `ADMIN`, an adult must have an `email` |

- E-mails are stored in lower case. IDs are random UUIDs created in the application.
- For membership in several households later, it is enough to replace the unique `user_id` with the pair `(household_id, user_id)` and remove the limit in the application layer.
- `spring.jackson.default-property-inclusion=non_null`.

## Step 9: Domain

- `domain/model/`: the `Household` aggregate with `Member`, `MemberType`, `MemberRole`, `MemberAccess`, `EmailAddress`, `User`. Pure Java.
- `Household` guards the rules: the founder is an administrator, at least one accepted administrator always remains, allowed transitions of the invitation state, a child is not an administrator, an adult has an e-mail.
- Rule violations as domain exceptions matching the codes from step 1.
- Unit tests for every rule.

## Step 10: Application layer and persistence

- `ports/in/`: `CreateHouseholdUseCase`, `GetHouseholdUseCase`, `AddMemberUseCase`, `UpdateMemberUseCase`, `RemoveMemberUseCase`, `AcceptInvitationUseCase`, `DeclineInvitationUseCase`, `GetCurrentUserUseCase`, `SignInUserUseCase`.
- `ports/out/`: `HouseholdPort`, `UserPort`. Adapters in `adapters/out/persistence/` with JPA entities separated from the domain and the mappers `HouseholdMapper`, `UserMapper`.
- Every use case on a household receives both the user ID and `householdId` and verifies the membership in the database. Queries for members always filter by `householdId`, never by `memberId` alone. A removed member thus loses access immediately.
- The administrator role is verified by the application layer, not just the controller.
- Changes of members and accepting an invitation lock the household row, so that two concurrent requests do not remove both of the last administrators.
- A violation of the uniqueness of `(household_id, email)` is converted to `EMAIL_ALREADY_USED`, of `user_id` to `ALREADY_IN_HOUSEHOLD`.

## Step 11: Sign-in

- **Common:** everything under `/api` except `/health` and `/auth/**` requires sign-in. A user who is not signed in gets `401` as a ProblemDetail, not a redirect. CSRF in the SPA mode, the token is in a cookie. Cookies are `Secure` outside the `local` and `test` profiles.
- **Stateless:** `SessionCreationPolicy.STATELESS`, request cache disabled. No `HttpSession`, no in-memory cache of users or memberships.
- **Token:** a JWT signed with the `DOMA_AUTH_SECRET` key, shared by all instances. It is required outside the `local` and `test` profiles. The library is part of the OAuth2 client.
- **Reading the token:** a custom filter that takes the JWT from the cookie. Do not use `oauth2ResourceServer()`, it disables the CSRF check for requests with a token, and that check is necessary with a cookie.
- **Sign-out** only deletes the cookie. A copied token would stay valid until it expires, the server cannot invalidate it. That is the price of the stateless solution, but the administrator can revoke access to the household immediately.
- **Password:** `doma.auth.test-users` (e-mail and bcrypt hash) in `application-local.yaml`. The controller and the list exist only in the `local` and `test` profiles. The password for local development is in the README.
- **Google:** `DOMA_GOOGLE_CLIENT_ID` and `DOMA_GOOGLE_CLIENT_SECRET`, paths according to the contract. The sign-in in progress (`state`, `nonce`, PKCE), which Spring keeps in the session by default, is stored in an encrypted HttpOnly cookie valid for 5 minutes through a custom `AuthorizationRequestRepository`. Without the client credentials the `GOOGLE` method is not offered in the `local` and `test` profiles, elsewhere the application does not start.
- **Account** in `SignInUserUseCase`: looked up by `google_subject`, then by e-mail, otherwise it is created. An unverified e-mail (`email_verified`) or an e-mail linked to a different Google account is rejected. Signing in alone does not add the user to a household, a member is linked to the account only by accepting an invitation.

## Step 12: REST

- Controllers on top of the generated interfaces, they only delegate to use cases. DTOs through MapStruct.
- `@RestControllerAdvice` converts domain exceptions and validation to ProblemDetail with `code` and `errors`.

## Step 13: BE tests and documentation

- **Integration tests** with Testcontainers and three users (administrator A, member A, administrator B):
  - a member gets `403` on adding, editing and removing,
  - administrator B gets `404` on reading household A and on every change of its members,
  - administrator B gets `404` when they combine their own household with the ID of a member from household A in the path,
  - an invited user gets `404` on the household before accepting and after declining, after accepting they see it,
  - a foreign invitation can be neither accepted nor declined (`404`), accepting while having their own household returns `409`,
  - a child with the administrator role returns `400`,
  - removing and demoting the last administrator returns `409`, even with concurrent requests and even when another administrator is invited,
  - the same e-mail in the same household returns `409`, in another one it passes,
  - a removed member with a valid token loses access,
  - Google: a new user, a user with an invitation, an unverified e-mail,
  - a request without a CSRF token returns `403`, even with a valid sign-in,
  - an expired or altered token returns `401`,
  - no response sets `JSESSIONID` and a token from one instance is valid in another one with the same key, including finishing the Google sign-in,
  - outside the `local` and `test` profiles `POST /auth/login` returns `404` and the `PASSWORD` method is not offered.
- `./mvnw verify` passes. Manually go through sign-in and member management with `curl` using the `local` profile.
- Update `docs/spec.md` (BE), `docs/TECH_STACK.md` (authentication is already decided), `docs/STATUS.md` and `README.md` (the `local` profile, test account, Google setup and `DOMA_AUTH_SECRET`). Go through `docs/IMPROVE.md`.
