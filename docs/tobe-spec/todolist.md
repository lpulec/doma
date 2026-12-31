# Doma: breakdown into tasks

A breakdown of the target assignment ([spec.md](spec.md), [spec-stravovani.md](spec-stravovani.md)) into successive changes of the application. Every task builds on the previous one and ends with a working application that can be started and verified manually. Every task includes the BE (including Flyway migrations and OpenAPI in `docs/openapi/service.yaml`), the FE and tests, unless stated otherwise.

## Overview

| # | Task | Size | Depends on |
|---|---|---|---|
| 1 | Application skeleton | S | — |
| 2 | Household, members and sign-in | M | 1 |
| 3 | Recipes: basic management | M | 2 |
| 4 | Recipes: search, photos and ratings | M | 3 |
| 5 | Meal plan: manual planning and history | M | 4 |
| 6 | Meal plan: automatic recommendation | L | 5 |
| 7 | Cooking for two days, diners and portions | M | 6 |
| 8 | Shopping list | L | 7 |
| 9 | Shopping list in the shop (offline, PWA) | M | 8 |
| 10 | AI estimates: shopping cost and nutritional values | M | 8 |

---

## 1. Application skeleton

A small task to verify the workflow. It contains no business logic.

**Scope**
- `backend/`: Spring Boot 4.2, Java 27, Maven Wrapper, directory structure according to the hexagonal architecture (`application/`, `domain/`, `adapters/`).
- PostgreSQL 19 in Docker (`docker-compose.yml`), Flyway with a first empty migration, `ddl-auto=validate`.
- The `GET /api/health` endpoint described in `docs/openapi/service.yaml`.
- `frontend/`: Angular 22 (standalone, zoneless), Angular Material, Tailwind 4, `cs` localization.
- App shell with navigation: a single item **Vaření**, selected by default, with an empty page.
- Instructions for running (README or `docs/`).

**How to verify**
- `docker compose up`, the BE and FE can be started according to the instructions.
- `GET /api/health` returns OK.
- The FE shows the navigation with Vaření selected, at the bottom on mobile and on the side on desktop.
- The build and tests of the BE and FE pass.

---

## 2. Household, members and sign-in

**Scope**
- Creating a household, whose administrator becomes the founder.
- The administrator adds, edits and removes members. A member is an **adult** or a **child**.
- The roles **administrator** and **member**. A child does not have to have their own access.
- User sign-in and separation of data by household.
    - a sign-in form for one test user whose password hash is in the configuration (or suggest another easily testable way)
    - a second option: signing in with a Google account

**How to verify**
- A member without the administrator role cannot change members.
- Data of one household are not visible from another.

---

## 3. Recipes: basic management

**Scope**
- Adding, editing, viewing and retiring a recipe, including a list of recipes.
- A recipe contains: name, number of portions, ingredients (amount and unit), instructions, preparation time, difficulty (easy, medium, hard), main ingredient, tags and suitability (lunch, dinner, both).
- A retired recipe is not shown in the list by default and can be returned.

**Out of scope:** photos, search, filtering and ratings (task 4), nutritional values (task 10).

**How to verify**
- A recipe can be created, edited, retired and returned. Validation of required fields works on both the FE and BE.

---

## 4. Recipes: search, photos and ratings

**Scope**
- Search by name and filtering by difficulty, preparation time, meal type and tags.
- Uploading and showing a recipe photo.
- Ratings of 1 to 5 stars for each member. An adult can enter a rating for a child. The average is shown.

**Decide before starting:** where to store photos.

**How to verify**
- Filters can be combined. The average rating matches the entered ratings. An unrated recipe is marked as such.

---

## 5. Meal plan: manual planning and history

**Scope**
- Creating a meal plan: start date and a length of 3, 7 or 14 days.
- A grid of lunches and dinners. Any recipe that is not retired can be manually chosen for each meal, a meal can be swapped or cleared.
- Marking meals when there is no cooking (e.g. weekday lunches).
- Saving the meal plan and a history of meal plans. A recipe shows when it was last cooked.

**Out of scope:** automatic recommendation (task 6), cooking for two days and portions (task 7).

**How to verify**
- A meal plan for 7 days has 14 meals. Meals marked as "no cooking" stay empty. After saving, the recipe shows the date it was last cooked.

---

## 6. Meal plan: automatic recommendation

The recommendation logic belongs in `domain/service/` and is covered by unit tests for each rule.

**Scope**
- Choosing the difficulty separately for weekdays and the weekend (all by default) and changing it for a specific meal.
- Recommending the whole period in one step. Each meal shows why it was chosen.
- Mandatory rules: meal type, difficulty, no repetition within the period, no retired recipes.
- Preferences: rating (unrated recipe = 3.5), meals not cooked for a long time, variety of the main ingredient, shorter preparation on weekdays, at most 2 unrated recipes per week.
- Locking a meal and recommending the rest again. A repeated suggestion offers a different combination.
- Too few recipes: a question about adding another difficulty level, otherwise spreading the repetitions as far apart as possible with a notice.

**How to verify**
- With enough recipes, meals do not repeat in a meal plan for 3, 7 and 14 days.
- Locked meals stay unchanged after a new recommendation.
- With a small number of recipes the application shows a question or a notice.

---

## 7. Cooking for two days, diners and portions

**Scope**
- **Cooking for two days:** a recipe takes the same meal on two consecutive days. The difficulty is judged by the day of cooking and the recommendation respects it.
- The default number of diners according to the composition of the household.
- Adjusting the number of adults and children for the whole meal plan or for one meal. The adjustment does not change the composition of the household.
- Recalculating the amount of ingredients from the recipe to the actual number of portions, shown with the meal.

**How to verify**
- A recipe for 4 portions in a household with 3 portions and two-day cooking shows ingredients for 6 portions.
- A visit at one meal changes neither the portions of other meals nor the household.

---

## 8. Shopping list

**Scope**
- Creating the list from the meal plan for the whole period.
- Adding up identical ingredients, converting units (g/kg, ml/l…), rounding up ingredients counted in pieces and merging forms of a name (rajče/rajčata).
- Adjustments: changing the amount, deleting, checking off, custom items.
- **„Mám doma“** (I have it at home) with the option to return the item.
- **Staples:** a manageable list of the household, automatically excluded and shown separately.
- Recalculation after a change of the meal plan while keeping manual adjustments, custom items and „mám doma“ choices. A notice when the amount of a „mám doma“ item increases.

**Decide before starting:** how to merge forms of a name (a fixed dictionary, normalization, or AI).

**How to verify**
- 500 g and 1 kg of flour give 1.5 kg. 2 tablespoons and 100 g stay separate.
- After swapping a meal in the meal plan, manual adjustments and „mám doma“ are kept.

---

## 9. Shopping list in the shop (offline, PWA)

**Scope**
- PWA: installation to the home screen, application cache through a service worker.
- Shopping mode: large touch targets, checking off and undoing it, bought items separated from the remaining ones.
- Offline: the list stored in IndexedDB, changes are synchronized to the server once the connection is restored.
- The list is shared within the household.

**How to verify**
- In DevTools in offline mode the list can be opened and checked off. Once the connection is restored, the changes appear for another member of the household.

---

## 10. AI estimates: shopping cost and nutritional values

**Scope**
- AI integration on the BE through an out port (replaceable adapter, mocked in tests).
- **Price:** an approximate price of items and of the whole shopping in Kč based on common packages. Without „mám doma“ items and staples. It is updated after a change of the list. A missing estimate is stated next to the total price.
- **Nutritional values:** per portion for an adult (energy, protein, carbohydrates, of which sugars, fat, of which saturates, fibre, salt), marked as an estimate. They can be overwritten manually, manually edited ones are not recalculated without a confirmation. A recipe can be saved without the estimate, the values are filled in later (asynchronously).

**Decide before starting:** AI provider and model, handling of the API key and cost limits.

**How to verify**
- The list works even when the AI is unavailable. The price is marked as approximate.
- A manually overwritten nutritional value does not change after editing ingredients without a confirmation.
- After finishing the task, all MVP acceptance criteria are met (spec-stravovani.md, chapter 9).
