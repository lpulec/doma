# FE plan: Meal plans and shopping lists

**Status: implemented against mocks, waiting for the user's review.** The input is the approved contract from [plan-api.md](plan-api.md). The BE is not needed, the FE runs against the mock server. Assignment: [intent.md](intent.md).

**Design:** the user chose [proposal C](design/proposal-c-paper-note.png) for shopping lists, with the checked items at the bottom in „V košíku“. Meal plans, the selection of recipes, creating a list by hand, the tablet width, dark mode and empty states are not drawn. They are described below and use the existing components and theme tokens.

## Approved by the user

Neither the intent nor the design decided these:

1. **Offered name of a list.** A single selected recipe or plan gives its name, more of them give „Nákup 2. ledna“ with today's date.
2. **A list created by hand** also ends on **Nákupní seznamy** with the new list at the top, the same as a list from recipes.
3. **Plans have no detail page.** The card shows everything a plan contains. Creating and editing are separate pages.
4. **Choosing recipes for a plan has no search**, only pages sorted by name, because `GET /recipes` cannot search. Search would be a change of the contract.
5. **Unsaved changes of a list.** Leaving the page asks first. There is no edit mode, so they are easy to overlook.

## Step 1: Mock server

- `schema.ts` is already regenerated.
- `mock/meal-plans.ts` and `mock/shopping-lists.ts` with their data files, `mock/server.ts` only calls them. Each sign-in gets its own copy of the data, as for recipes.
- The mock follows the contract including permissions, limits, error codes, `version` and the order from the newest. Adding up follows [plan-be.md](plan-be.md).
- Deleting a recipe in the mock also removes it from the plans.
- Data of the Novákovi household:
  - plans: one by Petra, one by Tomáš, two that share a recipe, one left without recipes,
  - shopping lists: one partly checked off and updated by someone else, one never updated, one completely checked off, one by a member who has left, a long name, an item without an amount.
- A new household has neither plans nor lists, which shows the empty states. `chyba@example.com` still gets `500`.

**Done when** all the endpoints work through `curl` on port 4300.

## Step 2: Shared code, routes and API services

```
core/api/             ingredient-units.ts
shared/ingredients/   amount.ts, ingredient-draft.ts, ingredient-fields.ts
shared/               plural.ts
features/meals/
  data/    meal-plan-api.ts, recipe-selection.ts, create-shopping-list.ts
  pages/   meal-plans-home.ts, meal-plan-edit.ts
  ui/      meal-plan-card.ts, meal-plan-form.ts, recipe-picker.ts, selection-bar.ts, shopping-list-dialog.ts
features/shopping/
  shopping.routes.ts
  data/    shopping-list-api.ts, shopping-list-draft.ts, overview.ts
  pages/   shopping-home.ts, shopping-list-detail.ts, shopping-list-create.ts
  ui/      list-link.ts, paper.ts, item-row.ts, save-bar.ts
```

| Address | Page | Title |
|---|---|---|
| `/stravovani/plany` | plans, a new tab | „Stravování“ |
| `/stravovani/plany/novy` | creating a plan | „Nový stravovací plán“ |
| `/stravovani/plany/:mealPlanId/upravit` | editing a plan | „Upravit stravovací plán“ |
| `/nakupni-seznamy` | overview of the lists | „Nákupní seznamy“ |
| `/nakupni-seznamy/novy` | creating a list by hand | „Nový nákupní seznam“ |
| `/nakupni-seznamy/:shoppingListId` | detail | „Nákupní seznam“ |

- **Moved from `meals`,** because shopping lists now need it too: parsing and formatting of an amount, the ingredient draft with its mapping and validation rules, the fields of one ingredient row, the units resource and the counting of plurals. Features may not import each other. The units resource belongs to `core`, because `shared` may not use the API address. The recipe form keeps its look and behaviour, its existing tests must pass without changes other than import paths.
- **Creating a list from recipes and plans** is called from `meals`, so both requests are in `meals/data/create-shopping-list.ts`. Afterwards it only navigates to the address of the overview.
- **Navigation:** „Nákupní seznamy“ with the icon `shopping_cart` between **Stravování** and **Domácnost**. The bottom bar then has three items and the + button. The long label may break into two lines, check it at 360 px.
- Everything new is loaded lazily, the initial bundle is at 488 kB of 500 kB.

## Step 3: Overview of shopping lists

- Each row is one link: the day and the short month on the left, then the name, the author, and „Poslední úprava: …“ if there was a change. Screen readers get the full date.
- **Width:** from 1024 px the overview is on the left and the chosen list on the right, with the chosen one highlighted. Below that they are two separate screens with the same addresses.
- From 1024 px nothing is opened by itself. The right side says „Vyberte seznam“, because the detail opens only by clicking.
- **Main action** „Vytvořit seznam“: the + button next to the navigation on a phone, through `PageActionSlot` and only while the overview is shown. From 768 px it is a button under the heading.
- The overview stays loaded next to the detail, so it is reloaded after creating, saving and deleting a list.
- Loading (a skeleton), an error with a retry, and the empty state „Zatím tu není žádný nákupní seznam“.

## Step 4: Detail and checking off

- **Paper:** a card with the indigo top edge, the amounts in their own column on the left, then the names, the check boxes on the right. It uses theme tokens, so dark mode has a dark paper.
- **Heading:** the name. Below it „Zbývá 7 z 10“ on a phone, with the right Czech plural („Zbývají 3 z 10“) and „Vše je v košíku“ when nothing remains. From 1024 px the author, the date and the last update instead.
- **Sections:** the remaining items, „Přidat položku“ right below them, then „V košíku (3)“, which is open at first and can be collapsed. It is missing while nothing is checked. Both sections keep the order of the list, so an unchecked item returns to its original place.
- **Checking off:** the whole right end of the row reacts, at least 48 × 48 px. The item moves at once and the request goes out in the background.
  - Requests for one item go one after another and the last choice wins, the same way as the rating of a recipe. Different items do not wait for each other.
  - When saving fails, the item returns and a snackbar says why.
  - `404` means that someone removed the item or the whole list, so the list is loaded again.
  - The focus stays near: on the next item of the section, or on the heading of „V košíku“ after the last one. The remaining count is announced politely.
- **Menu ⋮:** „Přejmenovat“ and „Smazat seznam“, for every member. On a phone it is to the left of the account avatar, which the shell always shows there and the drawing omits. Deleting uses `ConfirmDialog`, says that it cannot be undone, and leads to the overview with a snackbar.
- `404` of the whole list shows that it no longer exists, with a link to the overview.

## Step 5: Editing and creating a list

- **Editing in place:** tapping the text of a row turns it into the fields name, amount and unit with a delete icon. The text is a button with the label „Upravit položku Cibule“, so it works from the keyboard. Tapping the name of the list does the same for the name. Items in „V košíku“ can be edited too.
- One row is open at a time. Opening another one closes it and keeps its changes in the draft. A row with an error stays open.
- „Přidat položku“ opens a new empty row and focuses its name. A row left completely empty is dropped. Enter in a valid new row opens the next one, so that a list can be typed quickly.
- **Bottom bar** „Zahodit“ and „Uložit změny“ appears when a row is opened or something has changed. On a phone it covers the navigation. Nothing is sent until saving.
- **Draft and checks are separate.** Checking off works while editing and is saved at once. An unsaved new item has no check box yet. Saving waits for checks on their way, so that its response does not return an item to the old state.
- **Saving** sends `version`, the `id` of existing items and the whole list in its order. Errors are shown next to fields, `toSubmissionErrors` gets the names `items[0].name` and so on. A list may be saved without any item, it then shows „Seznam je prázdný“.
- **`409`:** the shared text „Zkuste to znovu“ would be wrong, because the same `version` fails every time. The bar says „Seznam mezitím upravil někdo jiný.“ with the action „Načíst aktuální seznam“, which drops the typed changes. Until then they stay on the screen.
- **Leaving with unsaved changes** opens `ConfirmDialog` „Zahodit změny?“.
- **Creating by hand:** the same paper with an empty name and one open empty row, without check boxes and without offering recipes or plans. At least one item is required. The button is „Vytvořit seznam“.

## Step 6: Selecting recipes and creating a list from them

- **Recipe card:** a check box at the right end, above the link that covers the card, at least 48 × 48 px and labelled „Vybrat recept Guláš“. Clicking anywhere else still opens the detail. A selected card has a highlighted border and background.
- **Selection bar** appears with the first selected recipe: „Vybráno: 3“, „Zrušit výběr“ and „Vytvořit nákupní seznam“. On a phone it is above the navigation, from 768 px at the bottom of the content.
- **The selection** is a service of `meals` holding the IDs and names. It survives paging, sorting, opening a detail and switching tabs. It is cleared by „Zrušit výběr“, after creating a list, and when the household or the user changes. A reload of the page clears it.
- At most 50 recipes. Then the remaining check boxes are disabled and the bar says „Najednou jde vybrat nejvýše 50 receptů“.
- **Dialog** „Nový nákupní seznam“ with the offered name and the button „Vytvořit seznam“. Afterwards the overview opens with the new list at the top and a snackbar.
- **Errors in the dialog:**
  - `recipeIds[0]`: someone has deleted the recipe. It is removed from the selection and the dialog names it, so the user can create the list without it.
  - `recipeIds`: „Seznam by byl příliš velký. Vyberte méně receptů.“

## Step 7: Meal plans

- **Tab** „Stravovací plány“ next to **Recepty**. The main action „Vytvořit plán“ goes through `PageActionSlot`, `MealsHome` already shows it from 768 px.
- **Card:** name, recipes, author and date. The first 5 recipes are shown, the rest opens with „Zobrazit všechny recepty (8)“.
- „Upravit“ and „Smazat“ only when `editable` is true. Deleting uses `ConfirmDialog` and says that recipes and shopping lists stay.
- **Selecting plans:** the same check box, bar and dialog as for recipes, at most 10 plans. A plan without recipes says „Plán nemá žádné recepty“ and its check box is disabled. `mealPlanIds[0]` is handled like `recipeIds[0]` and the plans are loaded again.
- **Form:** the name and the recipes, one component for creating and editing. The chosen recipes are on top in their order, each with a remove button. Below them are all the recipes by name, with check boxes and the existing paginator. At least one and at most 50 recipes, errors are next to fields.
- A recipe deleted while the form was open (`recipeIds[0]`) is named in the error and removed from the chosen ones.
- After saving, the tab opens with a snackbar. „Zrušit“ goes back. Opening the editing address of a plan that is not `editable` leads to the tab.
- Loading, an error with a retry, the empty state „Zatím tu není žádný stravovací plán“, and `404` of an edited plan.
- The confirmation of deleting a recipe also says that the recipe disappears from the plans.

## Step 8: Tests, documentation and demo

- **Vitest:**
  - moving items between the sections and back to the original place,
  - a failed check returns the item, quick repeated checks end with the last choice,
  - checks survive saving and discarding the draft, a new item has no `id` in the request,
  - dropping empty rows, mapping of server errors to rows, `409`,
  - the selection across pages, its limit and clearing, the offered name,
  - actions of a plan by `editable`, a plan without recipes cannot be selected.
- **Playwright against mocks**, on a phone and on a desktop:
  - creating a plan from recipes on two pages, then a list from it, which is at the top of the overview,
  - a list from two recipes sharing an ingredient has it once with the total amount,
  - a list typed by hand, no recipe or plan is offered,
  - checking off, undoing and a reload,
  - editing, adding and removing items, the last update is shown, checking off does not change it,
  - a member has no actions on someone else's plan but deletes someone else's list,
  - the detail next to the overview on a desktop, separate screens on a phone,
  - the empty states.
- Extend `navigation.spec.ts` with the new item.
- Go through the screens at 360, 390, 768, 1024 and 1280 px in light and dark mode and with the keyboard.
- `npm run lint`, `npm test`, `npm run build` without errors and warnings.
- Update `docs/spec.md` and `docs/STATUS.md`. Go through `docs/IMPROVE.md`.
- Run `npm run start:mock` and open the application in the browser.

## Out of scope

- Verification against the real BE. Once both are finished, go through "How to verify" in `intent.md`.
- Live updates. Changes made by other members show after the list is opened or loaded again.
- Checking off without a connection, it belongs to the offline mode (task 9).
- Changing the order of items by dragging.
