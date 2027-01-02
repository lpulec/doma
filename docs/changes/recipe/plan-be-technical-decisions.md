# BE plan: Technical decisions

**Status: in progress, the current state is in [STATUS.md](../../STATUS.md).** Technical decisions for implementing the rules in [plan-be.md](plan-be.md). The other inputs are the API contract from [plan-api.md](plan-api.md) and the coding rules in [STANDARDS_BACKEND.md](../../STANDARDS_BACKEND.md).

## Approved by the user

- **Ratings are saved outside the `Recipe` aggregate**, through their own port. `STANDARDS_BACKEND.md` requires approval for this. Reason: members rate the same recipe independently, so one rating must neither load the whole recipe nor collide with its edit or with another rating.
- **Lombok** is a new dependency, required by the new rule in `STANDARDS_BACKEND.md`. It is used in new classes and replaces the hand-written getters and setters of the existing entities.

## Database

Migration `V6__recipe.sql`:

| Table | Columns | Constraints |
|---|---|---|
| `recipe` | `id`, `household_id`, `author_id`, `author_name`, `name`, `portions`, `difficulty`, `instructions`, `notes`, `created_at`, `version` | references `household` and `app_user` (`author_id`), `portions` at least 1, index on `household_id` |
| `recipe_ingredient` | `recipe_id`, `position`, `name`, `amount`, `unit` | primary key `(recipe_id, position)`, `amount` `numeric(8,2)` above 0, `unit` only with `amount` |
| `label` | `id`, `household_id`, `name`, `name_key` | unique `(household_id, name_key)` |
| `recipe_label` | `recipe_id`, `label_id` | primary key of both |
| `recipe_rating` | `recipe_id`, `user_id`, `stars` | primary key `(recipe_id, user_id)`, `stars` 1 to 5 |

- Ingredients, recipe labels and ratings are deleted with the recipe (`ON DELETE CASCADE`).
- **Czech sorting:** `recipe.name` and `label.name` have the collation `"cs-x-icu"`, so that `Č` comes after `C` and `Ch` after `H`. Verify that the production PostgreSQL has ICU collations before merging.

## Author

- `author_id` is the **account**, not the member entry. The entry is deleted on removal and a returning member gets a new one, while the account stays the same. That is how the author gets their recipes back.
- `author_name` is stored with the recipe, so it survives the removal of the member. When an administrator renames a member with access, or an invitation is accepted, `author_name` is updated in all recipes of that account in the household, in the same transaction.
- The rename is a separate update of this one column. It does not increase the version of the recipe, and editing a recipe never writes the column.

## Permissions

- **Access:** every use case receives the user ID and `householdId` and verifies the membership with `HouseholdPort.findMembership`, which does not load the whole household. Without access it ends with `NotFoundException`.
- **Separation of data:** a recipe is always looked up by both `recipeId` and `householdId`.
- **Editing and deleting:** `Recipe` decides from the membership: the account is the author, or the member is an administrator. The same method fills in `editable`.

## Labels

- A label is stored when a recipe with it is saved, and stays offered even after no recipe uses it. Managing labels is not part of this change.
- `name_key` is the name in lower case, computed in the application. The first spelling wins.
- A new label is inserted with `on conflict do nothing` and then read, so that two members adding the same label at the same moment both succeed.
- A label repeated in one request is saved once.

## Units

- The list is in `application.yaml` as `doma.recipes.units`, read through `@ConfigurationProperties`. The application does not start with an empty list. Initial values: `g`, `kg`, `ml`, `l`, `ks`, `lžička`, `lžíce`, `hrnek`, `špetka`, `balení`, `stroužek`.
- A recipe stores the text of the unit. The domain receives the allowed units as a parameter and does not know where they come from.
- After a unit is removed from the configuration, existing recipes still show it, but it must be replaced the next time the recipe is edited.

## Ratings

- Saving is one `insert … on conflict do update`, so a double click or two devices cannot create two ratings or fail.
- When the recipe is deleted at the same moment, the violated foreign key becomes `404`.
- The average is computed in the query, not stored. A household has hundreds of recipes at most. It is rounded to one decimal place (HALF_UP) only for the response, sorting uses the exact value.

## List

- One query for the cards of the page with the average and the count, a second one for their labels, a third one for the total. Ingredients, the preparation steps and notes are not loaded.
- The order is chosen from a fixed set of `sort` and `direction` combinations, no text from the request gets into the query.
- **Stable order:** the chosen column, then `created_at` descending, then `id`. Without this, recipes with the same rating could repeat or go missing between pages.
- Sorting by rating uses `nulls last` in both directions.

## Simultaneous changes

- No locks. `@Version` on the recipe refuses the later of two simultaneous changes with `ConcurrentChangeException`. It does not cover a form opened before someone else's change, the same as for members.
- `ConcurrentChangeException` has no handler yet and ends with a server error. Add the mapping to `409` `CONCURRENT_CHANGE`. It also fixes the same known gap in changing members, so update that sentence in `docs/spec.md`.

## Structure

- `domain/model/`: `Recipe` (aggregate), `RecipeDetails`, `Ingredient`, `Difficulty`, `RecipeSummary`, `RecipePage`, `RatingSummary`, and the exceptions `NotFoundException` (shared), `RecipeChangeForbiddenException` and one for an invalid ingredient that carries the field.
- `ports/in/`: `AddRecipeUseCase`, `GetRecipeUseCase`, `ListRecipesUseCase`, `UpdateRecipeUseCase`, `DeleteRecipeUseCase`, `RateRecipeUseCase`, `ListLabelsUseCase`, `ListUnitsUseCase`.
- `ports/out/`: `RecipePort`, `LabelPort`, `RecipeRatingPort`.
- Persistence entities are separate from the domain, `RecipeMapper` and `RecipeWebMapper` map them.
- `HouseholdService` and `InvitationService` call `RecipePort` for the rename described above.

## REST and validation

- `RecipeController` implements the generated interface and only delegates.
- `NameTrimmingAdvice` also trims `RecipeRequest`: its name, labels, ingredient names, preparation steps and notes.
- `ProblemExceptionHandler` needs these additions:
  - an empty list is `REQUIRED`, today it would be `TOO_LONG`,
  - invalid query parameters and an unreadable body or unknown enum value return `400` `VALIDATION_FAILED`,
  - the new domain exceptions.
- The generator does not validate the allowed values of `size` (12, 24, 48) and the decimal places of `amount`. Both have to be validated in the application, otherwise `size=1000` gets through.

## Dependencies

Lombok, `lombok-mapstruct-binding` and both annotation processors in `maven-compiler-plugin`, Lombok before MapStruct. Verify that the version supports Java 27. `@Data` is not used. On constructors, `@NonNull` on the fields replaces `Objects.requireNonNull()`.

## Order of work

1. Dependencies, the migration and the units configuration.
2. The rules from `plan-be.md` one at a time: `/accept` writes a failing test in `RecipeAcceptanceIT`, `/tdd` makes it pass. Start with adding and viewing a recipe, then permissions, labels, ratings, the list and deleting.
3. The technical tests below, documentation.

## Done when

- Unit tests cover every rule of the recipe and its ingredients, `RecipeAcceptanceIT` has every example from `plan-be.md`.
- Integration tests also cover the technical decisions:
  - administrator B gets `404` on every recipe endpoint of household A, and when combining their own household with the ID of a recipe from household A,
  - Czech sorting, including `Č` and `Ch`,
  - paging through recipes with the same rating returns each exactly once,
  - the same new label added twice at the same moment is stored once,
  - two simultaneous ratings by one member leave one rating,
  - the later of two simultaneous edits returns `409`,
  - a renamed, removed and returning author,
  - a request without a CSRF token returns `403`.
- `./mvnw verify` passes.
- `docs/spec.md`, `docs/TECH_STACK.md` (Lombok) and `docs/STATUS.md` are up to date. Go through `docs/IMPROVE.md`.
