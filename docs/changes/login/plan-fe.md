# FE plan: Household, members and sign-in

**Status: done against mocks.** The integration with the BE is step 14 in [plan.md](plan.md).

Common decisions and order: [plan.md](plan.md). Assignment: [intent.md](intent.md).

## Step 2: Mock server and running the FE on its own

```
frontend/
  mock/server.ts          # HTTP server on top of node:http, port 8081, types from schema.ts
  mock/data.ts            # initial data
  mock/start.mjs          # starts the mock server and ng serve, stops both
  proxy.mock.conf.json    # /api -> localhost:8081
```
- `npm run start:mock` starts the FE on `http://localhost:4300`. `npm start` on port 4200 still points to the real BE.
- The mock follows the rules and error codes from step 1, including `403` for a member, `404` for a foreign household, the sign-in cookie and CSRF.
- Data are in memory and every sign-in gets its own copy. Tests thus do not affect each other and a page reload keeps the changes.
- Accounts with the password `doma`: `spravce@example.com`, `clen@example.com`, `novy@example.com` (without a household) and `pozvany@example.com` (with an invitation). Google on the mock directly signs in `novy@example.com`.
- The `X-Mock-Delay` header (or the `MOCK_DELAY` variable) and the account `chyba@example.com` (`500` on `/households/{householdId}`) can be used to trigger loading and the error state.
- The mock is not part of the production build. Add it to lint.

**Done when** `npm run start:mock` runs without the BE and database and `curl` through port 4300 passes sign-in and `GET /api/me`.

## Step 3: Modrotisk theme

- Transfer the values from `design/modrotisk/palette.css` to `src/styles.scss` through `mat.theme-overrides`. Add the tokens that the palette does not contain (`secondary`, `surface-container-highest`, `error-container` and similar), with the same contrast check.
- The Figtree font instead of Roboto in `index.html` and the theme typography. Material Symbols with the `FILL` axis for the selected item.
- Rounding and the arch shape as CSS variables.
- `shared/ui/`: logo, avatar, empty state, error state with a „Zkusit znovu“ button, skeleton.

## Step 4: Navigation and Stravování

- `Shell`: a floating bar up to 767 px, a narrow rail from 768 px, a side panel from 1200 px. The content is on a rounded panel from 768 px.
- Items: **Stravování** (`restaurant`) and **Domácnost** (`groups`). An avatar with a menu and sign-out.
- Rename `features/cooking` to `features/meals`. The page has the heading Stravování, tabs (`mat-tab-nav-bar`) and an empty state in the Recepty tab.
- Routes: `/` and `/stravovani` lead to `/stravovani/recepty`, then `/domacnost`, `/prihlaseni`, `/pozvanka` and `/zalozeni-domacnosti`. The last three are outside `Shell`.
- `withViewTransitions()`, disabled with `prefers-reduced-motion`.
- The main action of a mobile page is inserted into `Shell` by the page itself, so that `core` does not depend on `features`.

## Step 5: Sign-in, invitation and creating a household

```
core/auth/      session-api.ts, session.ts (signals, read-only), auth-guard.ts, household-guard.ts, guest-guard.ts
core/http/      problem-interceptor.ts, problem.ts (code -> Czech text)
features/login/
features/household/   data/household-api.ts, pages/create-household.ts, pages/invitation.ts
```
- `/me` is loaded before the first render of a protected route. Without sign-in the guard leads to `/prihlaseni`, with a pending invitation and no household to `/pozvanka`, without either to `/zalozeni-domacnosti`. A user with a household cannot get to these three pages.
- `/pozvanka`: „Domácnost Novákovi vás přidala. Připojit se?“ with the options „Připojit se“ and „Odmítnout“, several invitations as a list. A link „Založit vlastní domácnost“ and sign-out. Declining requires a confirmation and after the last invitation leads to creating a household.
- The current household is held by `core/auth/session.ts` as a signal (the first membership from `/me`) and API services take `householdId` from it. The ID is not in the page address, a household switcher is not being built now.
- `/prihlaseni` shows only the methods from `/auth/methods`. „Pokračovat přes Google“ is a regular link to `/api/auth/google`.
- A failed sign-in shows one common message and does not reveal whether the e-mail exists.
- Forms through Signal Forms, errors next to fields including those from the server, protection against double submission.
- Interceptor: `401` outside `/me` and sign-in leads to `/prihlaseni`, `403`, `5xx` and a network failure are announced by a snackbar.

## Step 6: Member management

- The `/domacnost` page: name, number of members with the correct Czech plural form, list. The state „Pozvánka čeká“ or „Pozvánka odmítnuta“ is shown on a member. Loading, error and empty data states.
- The administrator has a „Přidat člena“ button and a menu with „Upravit“ and „Odebrat“ on each member. A member does not see the actions.
- One form for both adding and editing: `MatBottomSheet` up to 767 px, otherwise `MatDialog`, both loaded only when opened. For a child the e-mail is optional and the role is not shown.
- Removal with a confirmation, the result in a snackbar. `LAST_ADMIN` and `EMAIL_ALREADY_USED` have an understandable text, the latter directly next to the field.
- When an administrator removes themselves or takes away their own role, `/me` is loaded again and the UI adapts.

## Step 7: FE tests, documentation and demo

- **Vitest:** guards, interceptor, showing actions by role, rules of the member form, translation of error codes. Adjust the existing `shell.spec.ts`.
- **Playwright against mocks** (`npm run e2e` starts `start:mock` on port 4300):
  - navigation at 390, 1024 and 1280 px,
  - sign-in and sign-out, wrong password,
  - a new user through Google creates a household,
  - an invited user accepts the invitation, another one declines it and creates their own household,
  - the administrator adds, edits and removes a member, the new member waits for acceptance,
  - a member does not see the actions,
  - the last administrator cannot be removed.
- Compare the screens with `layout.png` in light and dark mode, go through them with the keyboard.
- `npm run lint`, `npm test`, `npm run build` without errors and warnings.
- Update `docs/spec.md` (FE), `docs/TECH_STACK.md`, `docs/STATUS.md` and `README.md` (`start:mock`, mock accounts). Go through `docs/IMPROVE.md`.
- Run `npm run start:mock` and open the application in the browser.
