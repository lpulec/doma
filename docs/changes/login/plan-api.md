# API plan: Household, members and sign-in

**Status: done.** The contract is in [service.yaml](../../openapi/service.yaml).

Common decisions and order: [plan.md](plan.md). Assignment: [intent.md](intent.md).

## Step 1: REST API

Design it and write it into `docs/openapi/service.yaml`, descriptions in English.

| Method and path | Who may | Success | Errors |
|---|---|---|---|
| `GET /auth/methods` | anyone | `200` `{ methods: [PASSWORD, GOOGLE] }` | |
| `POST /auth/login` | anyone, only the `local`/`test` profile | `204` + sign-in cookie | `400`, `401`, `404` outside these profiles |
| `GET /auth/google` | anyone | `302` to Google | |
| `GET /auth/google/callback` | Google | `302` to `/`, on an error to `/prihlaseni?chyba=google` | |
| `POST /auth/logout` | anyone | `204`, deletes the cookie | |
| `GET /me` | signed-in user | `200` `CurrentUser` | `401` |
| `POST /invitations/{invitationId}/accept` | invited user | `200` `Membership` | `401`, `404`, `409` |
| `POST /invitations/{invitationId}/decline` | invited user | `204` | `401`, `404` |
| `POST /households` | signed-in user without a household | `201` `Household` | `400`, `401`, `409` |
| `GET /households/{householdId}` | member | `200` `Household` including members | `401`, `404` |
| `POST /households/{householdId}/members` | administrator | `201` `Member` | `400`, `401`, `403`, `404`, `409` |
| `PUT /households/{householdId}/members/{memberId}` | administrator | `200` `Member` | `400`, `401`, `403`, `404`, `409` |
| `DELETE /households/{householdId}/members/{memberId}` | administrator | `204` | `401`, `403`, `404`, `409` |

**Schemas**
- `CurrentUser`: `email`, `memberships` (a list of `Membership`, one at most for now) and `invitations` (a list of `Invitation`).
- `Membership`: `householdId`, `householdName`, `member` (`Member`).
- `Invitation`: `id`, `householdId`, `householdName`. Only pending invitations for the e-mail of the signed-in user.
- `Household`: `id`, `name`, `members`.
- `Member`: `id` (UUID), `name`, `type` (`ADULT`, `CHILD`), `role` (`ADMIN`, `MEMBER`), `access` (`NONE`, `INVITED`, `ACCEPTED`, `DECLINED`), optionally `email`. `NONE` is a child without an e-mail.
- `MemberRequest`: `name`, `type`, `role`, optionally `email`. The same body for adding and editing.
- `CreateHouseholdRequest`: `name`, `founderName`. The founder's e-mail is taken from the account.
- `LoginRequest`: `email`, `password`.
- `Problem`: the ProblemDetail fields, `code` and for validation `errors` (`field`, `code`).

**Rules**
- Names have 1 to 100 characters after trimming spaces, an e-mail at most 254. E-mails are compared case-insensitively.
- An adult must have an e-mail, a child does not have to. A child always has the `MEMBER` role, otherwise `400`.
- An e-mail may be used only once in one household. Several households can invite the same e-mail, so a foreign invitation blocks nobody and the API does not reveal that the e-mail exists elsewhere.
- `409` codes: `EMAIL_ALREADY_USED` (in the same household), `LAST_ADMIN`, `ALREADY_IN_HOUSEHOLD` (when creating a household and when accepting an invitation).
- The last administrator means the last administrator in the `ACCEPTED` state. An invited or declined one does not count.
- A household in which the user is not an accepted member returns `404`, the same as a non-existent one. The same applies to a member who does not belong to the household in the path, and to a foreign or resolved invitation.
- Optional fields are omitted, `null` is not sent.

**Invitations**
- Adding a member with an e-mail means an invitation (`INVITED`). No e-mail is sent to anyone, the invitation appears after signing in. The founder is `ACCEPTED` right away.
- After declining, the member stays in the list as `DECLINED`. The administrator can remove them or change the e-mail, which creates a new invitation.
- Changing the e-mail of an accepted member revokes their access and creates an invitation for the new e-mail. For the last administrator it returns `LAST_ADMIN`.
- A user with an invitation can create their own household instead.

**Tags** determine which interfaces the BE generates: `PasswordLogin`, `CurrentUser` (`/auth/methods`, `/me`), `Invitation`, `Household` and `SecurityFlow`. The last one contains Google and sign-out. These are served by Spring Security filters, so nobody implements its interface.

**Done when**
- `npm run generate:api` regenerates `schema.ts` and `npm run build` passes.
- `./mvnw verify` passes without changing the BE code, i.e. the generation can handle the contract.
- **The contract is approved. Only then do the next steps and part B begin.**
