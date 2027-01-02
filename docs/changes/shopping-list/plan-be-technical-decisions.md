# BE plan: Technical decisions

**Status: approved by the user, not started.** Technical decisions for implementing the rules in [plan-be.md](plan-be.md). The other inputs are the API contract from [plan-api.md](plan-api.md) and the coding rules in [STANDARDS_BACKEND.md](../../STANDARDS_BACKEND.md). What is not mentioned here is done the same way as for [recipes](../recipe/plan-be-technical-decisions.md).

## Approved by the user

- **Checking off is saved outside the `ShoppingList` aggregate**, through its own port. `STANDARDS_BACKEND.md` requires approval for this. Reason: several members check off items of one list at the same time and none of them may get `409`, so a check must neither load the whole list nor change its version.

## Database

Migration `V7__meal_plan_and_shopping_list.sql`:

| Table | Columns | Constraints |
|---|---|---|
| `meal_plan` | `id`, `household_id`, `author_id`, `author_name`, `name`, `created_at`, `version` | references `household` and `app_user`, index on `household_id` |
| `meal_plan_recipe` | `meal_plan_id`, `recipe_id`, `position` | primary key `(meal_plan_id, recipe_id)`, references `meal_plan` and `recipe`, index on `recipe_id` |
| `shopping_list` | `id`, `household_id`, `author_id`, `author_name`, `updated_by_id`, `updated_by_name`, `name`, `created_at`, `version` | references `household` and `app_user` (twice), `updated_by_id` and `updated_by_name` only together, index on `household_id` |
| `shopping_list_item` | `id`, `shopping_list_id`, `position`, `name`, `amount`, `unit`, `checked` | references `shopping_list`, index on `shopping_list_id`, `amount` `numeric(8,2)` above 0, `unit` only with `amount`, `checked` false by default |

- `meal_plan_recipe` is deleted with its plan and with its recipe, `shopping_list_item` with its list (`ON DELETE CASCADE`). The database removes a deleted recipe from the plans, `RecipeService` does not change.
- A shopping list has no reference to recipes or plans, so nothing can change it later.

## Adding up

In `domain/service/`, without Spring and without ports:

- `IngredientMatcher` decides whether two names mean the same ingredient: trimmed and in lower case. This is the only place to change when an LLM is added. No out port is created now.
- `IngredientSum` groups the ingredients by the matched name and the kind of unit, adds them up and writes the total.

| Kind of unit | Added up in |
|---|---|
| g, kg | g |
| ml, l | ml |
| any other unit | the same unit |
| an amount without a unit | without a unit |
| no amount | nothing is added up, listed once |

- A total in g or ml is written in kg or l when it is at least 1 kg or 1 l and has at most two decimal places there, otherwise it stays in g or ml. It applies to a single ingredient as well.
- Everything is calculated in `BigDecimal`, nothing is rounded.
- The order and the spelling come from the first occurrence, in the order of the request, then of the plan, then of the recipe.
- The conversion is fixed in the domain, not in `application.yaml`. Removing one of these four units from the configuration therefore also needs a change here.
- Recipes and plans use the same service. A plan only provides a list of recipe IDs, in which a recipe may be repeated.
- More than 500 items or a total above 999999.99 is refused with `ShoppingListTooLargeException`.

## Members, permissions and separation of data

- `author_id` and `updated_by_id` are accounts, the names are stored next to them, as for recipes.
- `HouseholdService` and `InvitationService` rename the member also in plans and lists, in the same transaction: the author of plans, and the author and the last change of lists. These are separate updates of the name columns which do not change the version.
- Every use case verifies the membership first. Plans, lists and items are always looked up together with `householdId`, otherwise `NotFoundException`.
- `MealPlan` decides who may edit it, the same way as `Recipe`, and the result also fills in `editable`.
- Recipe and plan IDs from the request are looked up within the household in one query. The first one that is missing is reported with its index in the request as it was sent, before repeated IDs are dropped.

## Editing a shopping list

- `ShoppingList` does the whole edit: it compares the version, pairs the items by `id`, and refuses an unknown or a repeated one. The version is compared first.
- An edit that changes neither the name nor the items is not saved, so the version and the last change stay.
- Every saved edit increases the version, even when only the amount of one item has changed. JPA does not do this for a change in a child row, so the increase has to be forced. Cover it with a test.
- Existing item rows are updated, not deleted and inserted again, so that a check made at the same moment is not lost.
- **Saving a list never writes `checked` of an existing item** (`updatable = false`). Only the separate port changes it.
- Units are validated against the configuration when typed items are saved, as for recipes. Items added up from recipes are not validated, because an older recipe may contain a unit that has since been removed.

## Checking off

- One `update` of `checked`, limited by the item, the list and the household. No row updated means `404`.
- Two members checking different items change different rows. For the same item the later request wins.
- An item removed at the same moment ends with `404`.

## Simultaneous changes

- No locks. `@Version` on the plan and on the list refuses the later of two simultaneous changes with `409`.
- For a list, the domain also compares `version` from the request, which covers a list opened before someone else's change.
- A recipe deleted while a plan with it is being saved violates the foreign key. It becomes `400` `INVALID` with the field `recipeIds`.
- A recipe deleted while a list is being created from a plan is left out, as if it had been deleted before.

## Reading

- Plans: one query for the plans and one for the names of their recipes, without loading the recipes.
- Lists: one query without the items.
- Both are ordered by `created_at` descending, then `id`.
- Ingredients for adding up: one new query in `RecipePort`, which returns the ingredients of the given recipes of the household. Every recipe has at least one, so a recipe missing from the result does not exist.

## Structure

- `domain/model/`: `MealPlan`, `MealPlanRecipe`, `ShoppingList` (aggregate), `ShoppingListItem`, `ShoppingListSummary`, and exceptions for an unavailable recipe or plan (with the index), a list that is too large, an invalid item (with the index and the property), and a forbidden change of a plan.
- `domain/service/`: `IngredientMatcher`, `IngredientSum`.
- `ports/in/`: `CreateMealPlanUseCase`, `GetMealPlanUseCase`, `ListMealPlansUseCase`, `UpdateMealPlanUseCase`, `DeleteMealPlanUseCase`, `CreateShoppingListUseCase` (by hand, from recipes, from plans), `GetShoppingListUseCase`, `ListShoppingListsUseCase`, `UpdateShoppingListUseCase`, `DeleteShoppingListUseCase`, `CheckItemUseCase`.
- `ports/out/`: `MealPlanPort`, `ShoppingListPort`, `ItemCheckPort`, and the new query in `RecipePort`.
- `MealPlanService` and `ShoppingListService`. One persistence and one web mapper for each of the two aggregates.
- A typed item has the same rules as `Ingredient`, so the check of an amount and a unit is shared with recipes, not copied.

## REST and validation

- `MealPlanController` and `ShoppingListController` implement the generated interfaces and only delegate.
- `NameTrimmingAdvice` also trims the five new requests with a name, including the names of items.
- `ProblemExceptionHandler` maps the new exceptions: `recipeIds[0]`, `mealPlanIds[0]`, `recipeIds` or `mealPlanIds` for a list that is too large, and `items[0].…`. The field names stay in the web layer.
- The decimal places of an item's amount have to be validated in the application, the generator does not do it.

## Order of work

1. The migration.
2. The rules from `plan-be.md` one at a time: `/accept` writes a failing test in `MealPlanAcceptanceIT` or `ShoppingListAcceptanceIT`, `/tdd` makes it pass. Plans first, then lists typed by hand, adding up, editing and checking off.
3. The technical tests below, documentation.

## Done when

- Unit tests cover the matching of names, adding up and the editing of a list. The acceptance tests have every example from `plan-be.md`.
- Integration tests also cover the technical decisions:
  - administrator B gets `404` on every plan and list endpoint of household A, and when combining their own household with an ID from household A, including an item,
  - B gets `400` when creating a plan or a list from a recipe or a plan of household A,
  - two checks of different items at the same moment are both saved and the version stays,
  - a check made between loading and saving an edit is kept,
  - the later of two simultaneous edits of a list and of a plan returns `409`, and so does an outdated `version`,
  - changing only the amount of an item increases the version,
  - a renamed, removed and returning member as the author and as the one who made the last change,
  - a request without a CSRF token returns `403`.
- `./mvnw verify` passes.
- `docs/spec.md` and `docs/STATUS.md` are up to date. Go through `docs/IMPROVE.md`.
