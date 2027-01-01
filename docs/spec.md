# Doma: specification (current state)

The FE supports sign-in, invitations, creating a household and managing members. **The BE has only the Google sign-in, creating and reading a household, managing members and answering an invitation so far**, so the FE works only against the mock server (`npm run start:mock`). Against the real BE it shows that the application cannot be loaded.

## Sign-in
- The `/prihlaseni` page offers only the methods enabled by the server: e-mail with a password (test user) and a Google account.
- A user who is not signed in is redirected to sign-in from every page. Sign-out is in the menu under the avatar.
- After signing in, the user continues according to their situation:
  - with a household to `/stravovani/recepty`,
  - with an invitation to `/pozvanka`, where they join, decline (with a confirmation) or go on to create their own household,
  - otherwise to `/zalozeni-domacnosti`, where they fill in the household name and their own name and become the administrator.

## Navigation and appearance
- The main navigation has the items **Stravování** (default) and **Domácnost**. Up to 767 px it is a floating bar at the bottom, from 768 px a narrow rail on the left, from 1200 px a side panel with labels.
- The main action of a page is a button next to the bar on mobile, otherwise a button next to the heading.
- Modrotisk palette, Figtree font, light and dark mode according to the system, Czech language.

## Meals (Stravování)
- `/stravovani` has the tab **Recepty** (`/stravovani/recepty`) with the recipes of the household. The BE has no recipes yet, so they work only against the mock server.
- **List:** cards with the name, average rating and number of ratings, difficulty, number of portions and the first two labels. An unrated recipe has an empty star. Without recipes there is an empty state.
  - Sorting by „Datum přidání“ (default, newest first), „Název“ or „Hodnocení“, in both directions. Unrated recipes are always last when sorting by rating.
  - 12, 24 or 48 recipes per page. Page, page size and sorting are in the address, so a reload and a return from a recipe keep them.
- **Detail** (`/stravovani/recepty/{recipeId}`): all the details, who added the recipe and when. Missing optional parts are left out.
- **Rating:** every member with access rates a recipe with 1 to 5 stars, saved right away, and may change the rating later.
- **Adding and editing** (`/stravovani/recepty/novy`, `/stravovani/recepty/{recipeId}/upravit`): required are the name, number of portions (1 to 100), difficulty („Snadný“, „Střední“, „Náročný“) and at least one ingredient. Optional are labels, preparation steps and notes.
  - An ingredient has a name and optionally an amount and a unit from a fixed list. A unit needs an amount.
  - Labels are free text. Those already used in the household are offered while typing, letter case does not matter.
- The author and an administrator may edit and delete a recipe (with a confirmation). Deleting is permanent and includes the ratings.

## Household (Domácnost)
- `/domacnost` shows the name, the count and the list of members: type (adult, child), role of an adult (administrator, member) and access state (invitation pending, invitation declined, no access).
- The administrator adds, edits and removes members (with a confirmation). A member sees the same list without actions.
- An adult must have an e-mail, a child does not have to and cannot be an administrator.
- An added member with an e-mail is invited and has no access until they accept. Changing the e-mail of an accepted member revokes their access and creates a new invitation.
- A household must have at least one administrator who has accepted the invitation. An e-mail may be used only once in a household.
- A user belongs to one household at most.

## API and backend
- The contract of the whole API is in `docs/openapi/service.yaml`.
- Of it, the BE implements:
  - `GET /api/health`: returns `200 OK` without a body when the application is running.
  - `GET /api/auth/google` and its callback: sign-in with Google. The first sign-in creates an account without a household. It is rejected when Google has not verified the e-mail or when the e-mail belongs to a different Google account. After a rejected or cancelled sign-in the user returns to `/prihlaseni?chyba=google`.
  - `GET /api/auth/methods`: sign-in methods to offer, for now only Google, or none when Google is not configured in development.
  - `GET /api/me`: e-mail of the signed-in user and their membership and pending invitations. Returns `401` when the account no longer exists.
  - `POST /api/invitations/{invitationId}/accept`: gives the invited user access to the household and returns their membership. Returns `409` when the user already has a household, and `404` when the invitation does not exist, belongs to a different e-mail or is no longer pending.
  - `POST /api/invitations/{invitationId}/decline`: the invited user stays in the member list as declined, without access, and cannot answer the invitation again. Returns the same `404` as accepting.
  - `POST /api/households`: creates a household with the signed-in user as its administrator with immediate access. Returns `409` when the user already has a household.
  - `GET /api/households/{householdId}`: the household with its members. Returns `404` when the household does not exist or the user has no access to it, which includes a user with a pending invitation.
  - `POST /api/households/{householdId}/members`: an administrator adds an adult or a child, who is invited and has no access yet. An adult must have an e-mail and a child cannot be an administrator (`400`). A child without an e-mail is not invited and has no access (`NONE`). An e-mail that another member of the household already has, even an invited or a declined one, is refused (`409`). Returns `404` when the household does not exist or the user has no access to it, and `403` when they are not its administrator.
  - `PUT /api/households/{householdId}/members/{memberId}`: an administrator changes a member's name, type, role and e-mail. A changed e-mail revokes the access and invites the new address, a child without an e-mail is left with no access. A different letter case does not count as a change. The last administrator who has access cannot lose the role or the access (`409`). A used e-mail, an adult without an e-mail and a child as an administrator are refused as when adding a member. Returns the same `404` and `403` as removing a member.
  - `DELETE /api/households/{householdId}/members/{memberId}`: an administrator removes a member, who loses access immediately. The last administrator who has access cannot be removed (`409`). Returns the same `404` and `403` as adding a member, and `404` also when the member is not in the household.
- The sign-in is a signed token in the `DOMA_AUTH` cookie, valid for 7 days. Without it every other endpoint returns `401`.
- When two people change the same member at the same moment, the later change is refused and nothing from it is saved. For now it returns a server error, the contract has `409` (`CONCURRENT_CHANGE`) for it.
- Invalid field values return `400` with the list of wrong fields.
- Every POST, PUT and DELETE must send the value of the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header, otherwise it returns `403`.
- The database is connected through Flyway (the `app_user` table with the accounts, `household` and `member`).
