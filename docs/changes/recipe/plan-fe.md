# FE plan: Recipes

**Status: done against the mock server.** The input is the approved contract from [plan-api.md](plan-api.md). The BE is not needed, the FE runs against the mock server. Assignment: [intent.md](intent.md).

## Step 1: Contract and mock server

- Done with the API plan: `schema.ts` is regenerated and `core/http/problem.ts` has a text for `CONCURRENT_CHANGE`.
- `mock/recipes.ts` with the recipe endpoints, `mock/server.ts` only calls it. The server has to pass it the query parameters, today it drops them.
- The mock follows the contract including permissions, error codes, label and unit rules, Czech sorting and unrated recipes at the end.
- Data of the Novákovi household: 30 recipes, so that there are 3 pages of 12. Include a recipe by Petra, by Tomáš and by someone who has left, an unrated recipe, one without labels, one with an ingredient without an amount, and a long name.
- A new household has no recipes, which shows the empty state. `chyba@example.com` still gets `500`.

**Done when** all the endpoints work through `curl` on port 4300.

## Step 2: Routes and API service

```
features/meals/
  meals.routes.ts
  data/    recipe-api.ts, recipe-list-params.ts, amount.ts, difficulty.ts
  pages/   recipes-home.ts, recipe-detail.ts, recipe-edit.ts
  ui/      recipe-card.ts, recipe-form.ts, label-input.ts, star-rating.ts, rating-summary.ts
```

| Address | Page | Title |
|---|---|---|
| `/stravovani/recepty` | list, in the existing tab | „Stravování“ |
| `/stravovani/recepty/novy` | adding | „Nový recept“ |
| `/stravovani/recepty/:recipeId` | detail | „Recept“ |
| `/stravovani/recepty/:recipeId/upravit` | editing | „Upravit recept“ |

- The detail and the form are separate pages without the tabs, with a link back to the list. The form is too long for the bottom sheet used for a member.
- `RecipeApi`: reads through `httpResource`, writes through `HttpClient`, `householdId` from `Session`.

## Step 3: List

- **Card:** name, labels, difficulty, number of portions and rating. The whole card is one link to the detail. The user chose [proposal B](design/recipe-card-b-rating.png): a low card with the rating in the arch on the left, one column on a phone, two on a desktop. Instead of the signal bars in that picture, difficulty is a coloured dot with a word, see option 2 in [the difficulty options](design/recipe-difficulty-options.png).
- **Difficulty:** „Snadný“ green, „Střední“ orange, „Náročný“ red, the same words in the detail and the form. The word is always shown, the colour is never the only information. The colours are new theme tokens for light and dark mode: `#2e7d32`/`#81c995`, `#b45309`/`#ffb870`, `#b3261e`/`#ffb4ab`.
- **Rating on the card:** the average with a decimal comma and the count, e.g. „4,5 (2)“. Without ratings „Zatím nehodnoceno“.
- **Sorting:** a choice of „Datum přidání“, „Název“ and „Hodnocení“ and a button that switches the direction and has a text label for screen readers. A new choice starts in its natural direction: newest first, A to Z, best rated first.
- **Paging:** `MatPaginator` with Czech texts and page sizes 12, 24 and 48.
- Page, page size, sorting and direction are in the address (`strana`, `velikost`, `razeni`, `smer`), so that the back button and a reload keep them. Invalid values fall back to the defaults. Changing the sorting or the page size returns to the first page.
- When the page no longer exists, e.g. after deleting its last recipe, the last existing page is shown.
- Loading (a skeleton of cards), an error with a retry, and the existing empty state.
- **Main action** „Přidat recept“ through `PageActionSlot` on a phone. From 768 px `MealsHome` shows the same action next to the heading.

## Step 4: Detail and rating

- All the details, ingredients as a list, preparation steps and notes with line breaks kept. Missing optional parts are not shown, not even their headings.
- „Přidal(a) …“ with the name and the date.
- **Rating:** five stars as a radio group that works with the keyboard, each with a label such as „4 hvězdičky“. It saves right away and the average and count are updated from the response. When saving fails, the previous value returns.
- „Upravit“ and „Smazat“ only when `editable` is true. Deleting uses `ConfirmDialog`, mentions that it cannot be undone and that the ratings are deleted too, then leads to the list with a snackbar.
- `404` shows that the recipe no longer exists, with a link to the list.

## Step 5: Form

- One `RecipeForm` with Signal Forms for both adding and editing. The fields are name, number of portions, difficulty (a segmented switch), labels, ingredients, preparation steps and notes.
- **Labels:** chips with autocomplete from `recipe-labels`. Enter or a comma adds the typed label, even an unknown one. A label differing only in letter case is not added twice. Without stored labels nothing is offered.
- **Ingredients:** rows with a name, amount and unit, starting with one empty row. „Přidat ingredienci“ adds a row and moves the focus to it. Each row has a remove button with the name of the ingredient in its label. Completely empty rows are not sent.
- **Amount:** accepts both a decimal comma and a decimal point, at most 2 decimal places.
- **Unit:** a select with the units from `ingredient-units` and an empty choice. A unit without an amount shows an error at the amount. A stored unit that is no longer on the list is shown and has to be replaced.
- Errors are shown next to fields. Extend `toSubmissionErrors` so that it finds nested fields such as `ingredients[0].amount`, the server numbers only the rows that were sent.
- After saving, both adding and editing lead to the detail with a snackbar. „Zrušit“ goes back.
- Opening the editing address of a recipe that is not `editable` leads to its detail.

## Step 6: Tests, documentation and demo

- **Vitest:** list parameters from the address, parsing of an amount, label input, ingredient rows, star rating including a failed save, showing actions by `editable`, nested server errors.
- **Playwright against mocks**, on a phone and on a desktop:
  - adding a recipe with several ingredients and a new label, which is then offered for another recipe,
  - a recipe without labels and with an ingredient without an amount,
  - missing required details,
  - editing and deleting one's own recipe,
  - a member has no actions on someone else's recipe, an administrator has them,
  - rating and changing the rating,
  - paging, page size, sorting both ways, and returning from the detail to the same page,
  - the empty state.
- Go through the screens at 390, 1024 and 1280 px in light and dark mode and with the keyboard.
- `npm run lint`, `npm test`, `npm run build` without errors and warnings. The new pages are loaded lazily, the initial bundle is close to its 500 kB limit.
- Update `docs/spec.md` and `docs/STATUS.md`. Go through `docs/IMPROVE.md`.
- Run `npm run start:mock` and open the application in the browser.

## Out of scope

- Connecting the FE to the real BE. It is step 14 of the `login` change and has not been done yet. Once both are finished, go through "How to verify" in `intent.md` against the real BE as well.
- A warning about unsaved changes when leaving the form.
