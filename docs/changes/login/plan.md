# Plan: 2. Household, members and sign-in

Assignment: [intent.md](intent.md). Visual design: [layout.png](design/layout.png), [preview.png](design/modrotisk/preview.png).

## Breakdown

| Plan | Steps | Needs | Result | Status |
|---|---|---|---|---|
| [plan-api.md](plan-api.md) | 1 | nothing | REST API contract | done |
| [plan-fe.md](plan-fe.md) | 2 to 7 | step 1 | FE that runs on its own against mocks | done |
| [plan-be.md](plan-be.md) | 8 to 13 | step 1 | BE verified by integration tests, without the FE | done, except the known gaps in [STATUS.md](../../STATUS.md) |
| this file | 14 | everything above | the whole application verified in the browser | not started |

- The FE and BE can be done in separate sessions, one after the other or at the same time. The only common input is the contract from step 1.
- When the BE or FE runs into an error in the contract, `service.yaml` is fixed and both sides are regenerated. The contract is not worked around.
- For now the FE works only with mocks. It will work against the real BE only after `plan-be.md` is finished.

## Decisions

| Topic | Choice |
|---|---|
| API file | the existing `docs/openapi/service.yaml`. Both the BE build and the FE type generation are wired to it, no second file is created |
| Household in the API | paths contain `householdId` (UUID). On every request the BE verifies in the database that the user is its member, otherwise it returns `404` |
| Multiple households | the API and database are ready (`/me` returns a list of memberships). For now a limit of one household per user applies, enforced in a single place in the application layer and by a unique index |
| Sign-in | the BE is stateless. The sign-in is carried by a signed JWT in an HttpOnly `SameSite=Lax` cookie, nothing is in the BE memory. Neither a restart nor multiple instances sign the user out |
| Sign-in validity | 7 days. A token older than 1 day is renewed on a request. It contains only the user ID, memberships and roles are read from the database |
| Membership | the administrator invites a member by e-mail, the member accepts or declines the invitation after signing in. Until they accept, they have no access to the household |
| CSRF | the `XSRF-TOKEN` cookie and the `X-XSRF-TOKEN` header, which Angular supports out of the box |
| Errors | ProblemDetail (RFC 9457) with a `code` field. The FE adds the Czech text to it |
| FE mocks | a small Node server without any additional dependency. It keeps data in memory, it is only a development tool. Unlike mocking in the browser, it also supports real cookies and the redirect to Google |
| Google | the OAuth2 sign-in is handled by the BE (Spring Security), the FE only navigates to `/api/auth/google` |
| New FE dependencies | none |
| New BE dependencies | `spring-boot-starter-security`, `spring-boot-starter-security-oauth2-client`, their test counterparts, MapStruct. Verify names and versions during implementation |

## Step 14: FE against the real BE

- `proxy.conf.json` must preserve the `Host` header, so that the return address for Google is `http://localhost:4200/api/auth/google/callback`.
- `npm run e2e:full`: one flow against the real BE and database (sign-in, creating a household, adding a member, sign-out).
- Manually verify signing in through Google, including accepting and declining an invitation.
- Go through all the points of "How to verify" in `intent.md`.
- Update `docs/STATUS.md`, start the application and open it in the browser.

## What the user must prepare

- By step 14: an OAuth client in the Google Cloud Console (type Web application) with the return address stated above. Without it everything works except the manual verification of the Google sign-in.

## Out of scope

- Membership in several households at once and a household switcher.
- Leaving a household after accepting an invitation. Only the administrator can remove a member.
