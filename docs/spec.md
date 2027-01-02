# Doma: specification (current state)

The FE supports sign-in, invitations, creating a household, managing members, recipes, meal plans and shopping lists. The BE implements all of it except signing out and the sign-in with e-mail and password; those work only against the mock server (`npm run start:mock`).

## Sign-in
- The `/prihlaseni` page offers only the methods enabled by the server: e-mail with a password (test user) and a Google account.
- Under the heading „Vítejte doma“ the page says „Recepty a správa vaší domácnosti na jednom místě.“ Under the Google button is the hint „Máte pozvánku do domácnosti? Použijte účet se stejným e-mailem, na který pozvánka přišla.“ When sign-in with a password is not offered, the text „Vyberte si, jak se chcete přihlásit. Samostatná registrace není potřeba a Doma neukládá vaše heslo.“ is above the button.
- A user who is not signed in is redirected to sign-in from every page. Sign-out is in the menu under the avatar.
- After signing in, the user continues according to their situation:
  - with a household to `/stravovani/recepty`,
  - with an invitation to `/pozvanka`, where they join, decline (with a confirmation) or go on to create their own household,
  - otherwise to `/zalozeni-domacnosti`, where they fill in the household name and their own name and become the administrator.

## Navigation and appearance
- The main navigation has the items **Stravování** (default), **Nákupní seznamy** and **Domácnost**. Up to 767 px it is a floating bar at the bottom, from 768 px a narrow rail on the left, from 1200 px a side panel with labels.
- The main action of a page is a button next to the bar on mobile, otherwise a button next to the heading.
- Modrotisk palette, Figtree font, light and dark mode according to the system, Czech language.

## Meals (Stravování)
- `/stravovani` has the tabs **Recepty** (`/stravovani/recepty`) with the recipes of the household and **Stravovací plány** (`/stravovani/plany`).
- **List:** cards with the name, average rating and number of ratings, difficulty, number of portions and the first two labels. An unrated recipe has an empty star. Without recipes there is an empty state.
  - Sorting by „Datum přidání“ (default, newest first), „Název“ or „Hodnocení“, in both directions. Unrated recipes are always last when sorting by rating.
  - 12, 24 or 48 recipes per page. Page, page size and sorting are in the address, so a reload and a return from a recipe keep them.
- **Detail** (`/stravovani/recepty/{recipeId}`): all the details, who added the recipe and when. Missing optional parts are left out.
- **Rating:** every member with access rates a recipe with 1 to 5 stars, saved right away, and may change the rating later.
- **Adding and editing** (`/stravovani/recepty/novy`, `/stravovani/recepty/{recipeId}/upravit`): required are the name, number of portions (1 to 100), difficulty („Snadný“, „Střední“, „Náročný“) and at least one ingredient. Optional are labels, preparation steps and notes.
  - An ingredient has a name and optionally an amount and a unit from a fixed list. A unit needs an amount.
  - Labels are free text. Those already used in the household are offered while typing, letter case does not matter.
- The author and an administrator may edit and delete a recipe (with a confirmation). Deleting is permanent, includes the ratings and removes the recipe from the meal plans.
- **Selection for a shopping list:** each card has a check box. With the first chosen recipe a bar appears with „Vybráno: N“, „Zrušit výběr“ and „Vytvořit nákupní seznam“. The selection (at most 50 recipes) survives paging, sorting, opening a recipe and switching tabs, but not a reload.

### Meal plans (Stravovací plány)
- A plan is a named group of recipes, without days. Every member with access views and creates plans, the author and administrators edit and delete them (deleting with a confirmation).
- The tab shows cards from the newest: name, author, date and the first 5 recipes, the rest after „Zobrazit všechny recepty (N)“. A plan has no detail page.
- Creating and editing (`/stravovani/plany/novy`, `/stravovani/plany/{mealPlanId}/upravit`): a name (up to 100 characters, trimmed) and 1 to 50 recipes, each only once, chosen from all recipes of the household by name, without search.
- Up to 10 plans can be chosen for a shopping list. A plan without recipes (all were deleted) cannot be chosen.

### Creating a shopping list from recipes or plans
- The dialog „Nový nákupní seznam“ offers a name: that of the single chosen recipe or plan, otherwise „Nákup 2. ledna“ with today's date. Afterwards the overview of the lists opens with the new list at the top.
- Ingredients with the same name (regardless of letter case and surrounding spaces) are added up in the same unit, g with kg and ml with l. An ingredient without an amount is listed once, separately. A recipe in two chosen plans counts twice.
- A total in g or ml is written in kg or l when it is at least 1 kg or 1 l and needs at most two decimal places there. A list with more than 500 items or an amount above 999999.99 is not created.

## Shopping lists (Nákupní seznamy)
The list is a snapshot, later changes of recipes and plans do not affect it. Every member with access views, edits and deletes every list.
- **Overview** (`/nakupni-seznamy`), from the newest: day and month, name, author and „Poslední úprava: …“ once someone has changed it. From 1024 px the chosen list is shown next to the overview, below it on its own screen.
- **By hand** („Vytvořit seznam“, `/nakupni-seznamy/novy`): a name and at least one item, without recipes and plans.
- **Detail** (`/nakupni-seznamy/{shoppingListId}`): amounts, names and check boxes. Checked items move to „V košíku“ at the bottom and return to their place when unchecked. A check is saved at once and does not change who last updated the list.
- **Editing in place:** tapping an item or the name of the list turns it into fields, „Přidat položku“ adds one. Nothing is saved until „Uložit změny“, leaving earlier asks first. If someone else has saved the list in the meantime, saving is refused and „Načíst aktuální seznam“ loads theirs, dropping the typed changes.
- Changes by other members show after the list is opened or loaded again, there are no live updates and no offline mode.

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
  - `POST /api/households/{householdId}/recipes`: a member with access adds a recipe, which keeps their account and name. Returns `404` when the household does not exist or the user has no access to it.
  - `GET /api/households/{householdId}/recipes`: a page of the recipes of the household, sorted by `sort` (`CREATED` by default, `NAME` in Czech order, `RATING` by the exact average) and `direction` (`DESC` by default). Unrated recipes are last in both directions of `RATING`, recipes equal in the chosen order are newest first. The page size `size` is 12 (default), 24 or 48, anything else is refused with `400` and the field error.
  - `GET /api/households/{householdId}/recipes/{recipeId}`: the recipe. Returns `404` also when the household has no such recipe.
  - `PUT` and `DELETE` on the same address: only the member who added the recipe and administrators, others get `403`. Who added it does not change, and they keep this right when removed and added again. The recipes of a removed member stay, with their name. Recipes show the current name: renaming a member with access, or accepting an invitation, updates it. A recipe without a name, number of portions, difficulty or at least one ingredient, or with a number of portions outside 1 to 100, is refused with `400` and the field errors. The same goes for an ingredient with an amount of 0 or with more than two decimal places, a unit without an amount or a unit which is not on the list. The list of units is set in the configuration (`doma.recipes.units`). Of two simultaneous changes the later one is refused with `409` `CONCURRENT_CHANGE`, the same as for members. Spaces around the name, labels, ingredient names, preparation steps and notes are removed before validation; a name, label or ingredient name of only spaces is refused, preparation steps or notes of only spaces count as missing. A label is stored for the household when a recipe with it is saved and stays offered even when no recipe uses it. Labels which differ only in letter case are the same one, the first spelling is used, and a label repeated in one recipe is kept once. `GET /api/households/{householdId}/recipe-labels` returns them sorted by name in Czech order; without access it returns `404`. The labels of a recipe, sorted by name, are returned with its detail and with its card in the list.
  - `PUT /api/households/{householdId}/recipes/{recipeId}/rating`: a member with access rates a recipe with 1 to 5 whole stars and gets the average, the number of ratings and their own stars; other values are refused with `400`, and it returns the `404` above. Each account has one rating per recipe, rating again replaces it. Ratings of removed members still count. The detail of a recipe shows the same three values; the average is rounded to one decimal place and missing when nobody has rated the recipe. The cards of the list show the average and the number of ratings the same way, without the member's own stars. `GET /api/ingredient-units` returns the configured units in their order to any signed-in user. `editable` of a recipe says whether the signed-in member may change it.
  - `GET` and `POST /api/households/{householdId}/meal-plans`, `GET`, `PUT` and `DELETE` on a plan: every member with access views and creates plans, only the author and administrators change and delete them (`403`). A plan needs a name and 1 to 50 recipes of the household. `editable` says whether the signed-in member may change it.
  - `GET` and `POST /api/households/{householdId}/shopping-lists`, `POST .../shopping-lists/from-recipes` and `.../from-meal-plans`, `GET`, `PUT` and `DELETE` on a list and `PUT .../items/{itemId}/checked`: every member with access does all of it. Items typed by hand follow the rules of recipe ingredients. An edit sends the `version` it was made from, and one which changes nothing keeps the version and who last updated the list.
  - For plans and lists: a household without access, and a plan, list or item which the household does not have, give `404`. A recipe or plan in a request which the household does not have, a plan without recipes and a list over the limits give `400` with the field. An item `id` which is not in the list or is repeated gives `400`. An outdated `version` and the later of two simultaneous changes give `409` `CONCURRENT_CHANGE`. Both show the current name of a member, the same way as recipes.
- The sign-in is a signed token in the `DOMA_AUTH` cookie, valid for 7 days. Without it every other endpoint returns `401`.
- When two people change the same member at the same moment, the later change is refused with `409` `CONCURRENT_CHANGE` and nothing from it is saved.
- Invalid field values return `400` with the list of wrong fields.
- Every POST, PUT and DELETE must send the value of the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header, otherwise it returns `403`.
- The database is connected through Flyway (the `app_user` table with the accounts, `household`, `member` and the tables of recipes, meal plans and shopping lists).
