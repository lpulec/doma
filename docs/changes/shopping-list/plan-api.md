# API plan: Meal plans and shopping lists

**Status: done, approved by the user.** The contract is in `service.yaml`, `schema.ts` is regenerated, the FE and BE builds and tests pass. Assignment: [intent.md](intent.md).

**Order:** this plan first. Once the contract is in `service.yaml`, the BE (`plan-be.md`, `plan-be-technical-decisions.md`) and the FE (`plan-fe.md`) can be done in any order, the contract is their only common input. An error found in the contract later is fixed in `service.yaml` and both sides are regenerated, it is not worked around.

## Approved by the user

The intent does not decide these:

1. **Three endpoints for creating a list**, one for each way, instead of one body with optional parts. Each accepts only its own input, so recipes, plans and typed items cannot be mixed.
2. **Version of a shopping list.** Everyone in the household edits the same list, so a form opened before someone else's change would silently overwrite it. The detail returns `version` and saving sends it back, an outdated one is refused with `409`. Recipes do not have this, and plans do not get it either, because only their author and administrators edit them.
3. **Checking off is a separate endpoint.** It changes neither `version` nor who last updated the list, so shopping and editing at the same time do not block each other. Several members may check off items of one list at the same time, none of them gets `409`. For the same item the last request wins.
4. **No paging** of plans and shopping lists. A household creates about one a week and may delete them. Both are returned newest first, in an object, so that paging can be added later.

## Endpoints

Write them into `docs/openapi/service.yaml` under the new tags `MealPlan` and `ShoppingList`, descriptions in English. All paths start with `/households/{householdId}`. Every endpoint can also return `401`, every POST, PUT and DELETE also `403` for a missing CSRF token.

**Meal plans**

| Method and path | `operationId` | Who may | Success | Errors |
|---|---|---|---|---|
| `GET /meal-plans` | `listMealPlans` | member | `200` `MealPlans` | `404` |
| `POST /meal-plans` | `createMealPlan` | member | `201` `MealPlan` | `400`, `404` |
| `GET /meal-plans/{mealPlanId}` | `getMealPlan` | member | `200` `MealPlan` | `404` |
| `PUT /meal-plans/{mealPlanId}` | `updateMealPlan` | who created it, administrator | `200` `MealPlan` | `400`, `403`, `404`, `409` |
| `DELETE /meal-plans/{mealPlanId}` | `deleteMealPlan` | who created it, administrator | `204` | `403`, `404`, `409` |

**Shopping lists**

| Method and path | `operationId` | Who may | Success | Errors |
|---|---|---|---|---|
| `GET /shopping-lists` | `listShoppingLists` | member | `200` `ShoppingLists` | `404` |
| `POST /shopping-lists` | `createShoppingList` | member | `201` `ShoppingList` | `400`, `404` |
| `POST /shopping-lists/from-recipes` | `createShoppingListFromRecipes` | member | `201` `ShoppingList` | `400`, `404` |
| `POST /shopping-lists/from-meal-plans` | `createShoppingListFromMealPlans` | member | `201` `ShoppingList` | `400`, `404` |
| `GET /shopping-lists/{shoppingListId}` | `getShoppingList` | member | `200` `ShoppingList` | `404` |
| `PUT /shopping-lists/{shoppingListId}` | `updateShoppingList` | member | `200` `ShoppingList` | `400`, `404`, `409` |
| `DELETE /shopping-lists/{shoppingListId}` | `deleteShoppingList` | member | `204` | `404`, `409` |
| `PUT /shopping-lists/{shoppingListId}/items/{itemId}/checked` | `checkShoppingListItem` | member | `204` | `400`, `404` |

Existing endpoints are enough for the rest: `GET /recipes` for selecting recipes, `GET /ingredient-units` for the units of items. Add to the description of `deleteRecipe` that the recipe also disappears from the meal plans.

## Schemas

**Meal plans**
- `MealPlans`: `items` (`MealPlan`), newest first.
- `MealPlan`: `id`, `name`, `recipes` (`MealPlanRecipe`), `authorName`, `createdAt`, `editable`. `recipes` may be empty after their recipes are deleted. `editable` tells whether the signed-in user may edit and delete the plan, the same as for a recipe.
- `MealPlanRecipe`: `id`, `name` (the current name of the recipe).
- `MealPlanRequest`: `name`, `recipeIds`. The same body for creating and editing, editing replaces everything in it. The order of recipes is kept.

**Shopping lists**
- `ShoppingLists`: `items` (`ShoppingListSummary`), newest first.
- `ShoppingListSummary`: `id`, `name`, `authorName`, `createdAt`, optionally `updatedByName`.
- `ShoppingList`: the same as the summary, and `items` (`ShoppingListItem`) and `version`.
- `ShoppingListItem`: `id`, `name`, `checked`, optionally `amount` and `unit`.
- `CreateShoppingListRequest`: `name`, `items` (the existing `Ingredient`).
- `ShoppingListFromRecipesRequest`: `name`, `recipeIds`.
- `ShoppingListFromMealPlansRequest`: `name`, `mealPlanIds`.
- `UpdateShoppingListRequest`: `name`, `version`, `items` (`ShoppingListItemRequest`).
- `ShoppingListItemRequest`: `name`, optionally `id`, `amount` and `unit`.
- `CheckItemRequest`: `checked`.

**Behaviour to describe in the contract**
- `updatedByName` is missing until the name or the items are changed for the first time.
- Editing a list replaces its items. An item with an `id` keeps its check, an item without one is new and not checked, and an item left out is removed. The order of items is kept.
- The name of a list is always sent by the FE. The name offered for a list from recipes or plans is prepared by the FE, no endpoint is needed.
- A recipe or a plan repeated in one request counts once. A recipe which is in two selected plans counts twice.

## Limits

The intent sets only the lower limits, the upper ones are technical.

| Field | Limit |
|---|---|
| `name` of a plan, a list and an item | 1 to 100 characters |
| `recipeIds` | 1 to 50 |
| `mealPlanIds` | 1 to 10 |
| `items` when creating a list | 1 to 500 |
| `items` when editing a list | 0 to 500, the intent requires an item only when creating |
| `amount`, `unit` | the same as for an ingredient of a recipe |

Names are trimmed before validation.

## Errors

- `403` `FORBIDDEN` is also for a member who may view the plan but not change it.
- `404` is the same for a foreign household, a plan or a list of another household and one that does not exist. Checking off an item that someone has removed in the meantime is also `404`.
- `400` `INVALID` for a recipe or a plan in the request body that does not exist or belongs to another household, both look the same. `field` is e.g. `recipeIds[0]`.
- `400` `INVALID` with the field `mealPlanIds[0]` for a plan without recipes.
- `400` `INVALID` with the field `recipeIds` or `mealPlanIds` when the created list would exceed the limits of items or amounts.
- `400` `INVALID` with the field `items[0].id` for an item that is not in the list or is repeated. `version` is checked first, so an item removed by someone else ends with `409`.
- `409` `CONCURRENT_CHANGE` for two simultaneous changes of the same plan or list, and for an outdated `version` of a list. Reword the shared `Conflict` description, today it mentions only a member and a recipe.
- No new problem or field code is needed.

## To resolve in the BE plan

- **The unit of a converted sum.** Amounts have at most two decimal places, so 1 kg and 5 g cannot be 1.005 kg. The result has to be in the smaller unit (1005 g) whenever the larger one would not be exact. `/discover` decides the whole rule, the contract does not depend on it.
- **Names of members.** Assumed the same as for recipes: `authorName` and `updatedByName` stay after the member leaves and follow a rename.

## Done when

- The contract in `service.yaml` matches this approved plan. Any difference the generator forces is approved by the user before the BE and FE begin.
- `npm run generate:api` regenerates `schema.ts` and `npm run build` passes.
- `./mvnw verify` passes without changing the BE code, i.e. the generator can handle the contract. An interface without a controller is fine.
