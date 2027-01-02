# API plan: Recipes

**Status: done, confirmed by the user.** The contract is in `service.yaml`, `schema.ts` is regenerated, the FE and BE builds and tests pass. Assignment: [intent.md](intent.md). Rules: [plan-be.md](plan-be.md).

**Order:** this plan first. Once the contract is in `service.yaml`, [plan-be-technical-decisions.md](plan-be-technical-decisions.md) and [plan-fe.md](plan-fe.md) can be done in any order, the contract is their only common input. An error found in the contract later is fixed in `service.yaml` and both sides are regenerated, it is not worked around.

## Endpoints

Write them into `docs/openapi/service.yaml` under a new tag `Recipe`, descriptions in English. Every endpoint can also return `401`.

| Method and path | Who may | Success | Errors |
|---|---|---|---|
| `GET /households/{householdId}/recipes` | member | `200` `RecipePage` | `400`, `404` |
| `POST /households/{householdId}/recipes` | member | `201` `Recipe` | `400`, `403` (CSRF), `404` |
| `GET /households/{householdId}/recipes/{recipeId}` | member | `200` `Recipe` | `404` |
| `PUT /households/{householdId}/recipes/{recipeId}` | who added it, administrator | `200` `Recipe` | `400`, `403`, `404`, `409` |
| `DELETE /households/{householdId}/recipes/{recipeId}` | who added it, administrator | `204` | `403`, `404`, `409` |
| `PUT /households/{householdId}/recipes/{recipeId}/rating` | member | `200` `RecipeRating` | `400`, `403` (CSRF), `404` |
| `GET /households/{householdId}/recipe-labels` | member | `200` `RecipeLabels` | `404` |
| `GET /ingredient-units` | signed-in user | `200` `IngredientUnits` | |

**Parameters of the list**

| Name | Values | Default |
|---|---|---|
| `page` | from 0 | 0 |
| `size` | 12, 24, 48 | 12 |
| `sort` | `NAME`, `CREATED`, `RATING` | `CREATED` |
| `direction` | `ASC`, `DESC` | `DESC` |

A page after the last one returns `200` with no items and the correct `totalItems`.

## Schemas

- `RecipePage`: `items` (`RecipeSummary`), `page`, `size`, `totalItems`.
- `RecipeSummary` (the card): `id`, `name`, `labels`, `difficulty`, `portions`, `rating` (`RatingSummary`).
- `RatingSummary`: `count`, optionally `average`. The average is rounded to one decimal place and is missing when nobody has rated the recipe.
- `RecipeRating`: `count`, optionally `average` and `own` (the stars of the signed-in user).
- `Recipe`: `id`, `name`, `portions`, `difficulty`, `labels`, `ingredients`, optionally `instructions` and `notes`, `authorName`, `createdAt`, `rating` (`RecipeRating`), `editable`. `editable` tells whether the signed-in user may edit and delete the recipe, so that the FE does not repeat the rule.
- `RecipeRequest`: `name`, `portions`, `difficulty`, `labels`, `ingredients`, optionally `instructions` and `notes`. The same body for adding and editing, editing replaces everything in it.
- `Ingredient`: `name`, optionally `amount` and `unit`. The order of ingredients is kept.
- `Difficulty`: `LOW`, `MEDIUM`, `HIGH`.
- `RatingRequest`: `stars`.
- `RecipeLabels`: `labels`, a list of texts sorted by name.
- `IngredientUnits`: `units`, a list of texts in the order in which they are offered.

## Limits

The intent does not set the upper limits, they are technical.

| Field | Limit |
|---|---|
| `name` of a recipe and of an ingredient | 1 to 100 characters |
| `portions` | a whole number from 1 to 100 |
| `labels` | at most 20, each 1 to 30 characters |
| `ingredients` | 1 to 100 |
| `amount` | 0.01 to 999,999.99, at most 2 decimal places |
| `unit` | one of `GET /ingredient-units`, only together with `amount` |
| `instructions`, `notes` | at most 10,000 characters |
| `stars` | a whole number from 1 to 5 |

Texts are trimmed before validation. Empty `instructions` and `notes` are treated as missing.

## Errors

- `403` `FORBIDDEN` is for a member who may view the recipe but not change it. Reword the shared `Forbidden` description, today it mentions only an administrator and CSRF.
- `404` is the same for a foreign household, a recipe of another household and a recipe that does not exist.
- `409` `CONCURRENT_CHANGE` is for two simultaneous changes of the same recipe. Reword the shared `Conflict` description, today it mentions only a member.
- No new problem or field code is needed: an unknown unit, a unit without an amount and a number outside its limits are `INVALID`.
- `field` of a nested error has the form `ingredients[0].amount`. Add this to the description of `FieldError`.

## Done when

- `npm run generate:api` regenerates `schema.ts` and `npm run build` passes. The current `schema.ts` is older than the contract and lacks `CONCURRENT_CHANGE`, so the build needs a text for this code in `frontend/src/app/core/http/problem.ts`.
- `./mvnw verify` passes without changing the BE code, i.e. the generator can handle the contract. An interface without a controller is fine.
- The contract in `service.yaml` matches this approved plan. Any difference the generator forces is approved by the user before the BE and FE begin.
