# Recipes: adding, browsing and rating

As a user I want to add a recipe by typing in all its details, so that my household has its recipes in one place, can browse them and rate them.

## Scope

### Recipe
- A recipe belongs to a household and contains:
  - name,
  - number of portions,
  - preparation difficulty: low, medium or high (in the UI „Snadný“, „Střední“, „Náročný“),
  - labels: optional, unknown label is added, input is offered from known labels,
  - ingredients, each with a name and optionally an amount (a number) and a unit from a fixed list,
  - preparation steps,
  - notes,
  - who added it,
  - rating of 1 to 5 stars.
- Who added the recipe is filled in by the application according to the signed-in user and cannot be changed.

### Permissions

| Action | Who |
|---|---|
| View recipes | every member with access to the household |
| Add a recipe | every member with access to the household |
| Rate a recipe | every member with access to the household, including the one who added it |
| Edit or delete a recipe | the member who added it and every administrator |

### Screens
- **List** in the existing **Recepty** tab (`/stravovani/recepty`): recipes as small cards with a shortened version of the recipe. The list is paged and the user can choose the page size. Without recipes, the empty state stays. Can be sorted by (name, date of creation, rating)
- **Detail:** opens after clicking a card and shows the whole recipe. Members rate the recipe here. Whoever may edit and delete the recipe also has these actions here.
- **Adding and editing:** a form with all the details except the rating and who added the recipe. Labels already stored in the household are offered while typing, any other can be typed.

## Out of scope
- Planning breakfasts, lunches and dinners. A label such as „Oběd“ is only information about the recipe.
- Search, filtering.
- Importing a recipe from a URL, text or photo.
- Other recipe details from `docs/tobe-spec/spec-stravovani.md`: photo, preparation time, main ingredient, nutritional values.
- Retiring a recipe and returning it. A recipe is deleted instead.
- Entering a rating for a child without their own access.

## How to verify
- A member adds a recipe with several ingredients. Another member of the household sees it in the list and in the detail, including who added it.
- The member who added the recipe and an administrator can edit and delete it. Another member is not offered these actions and the API refuses them.
- After the member who added a recipe is removed from the household, the recipe stays with their name and their ratings still count. When they come back, they can edit and delete the recipe again.
- A recipe can be saved with several labels, which are shown on the card and in the detail, or without any label. A new label is then offered for other recipes of the household.
- The list can be sorted by name, date of creation and rating in both directions. Unrated recipes are always last when sorting by rating.
- An ingredient can be saved without an amount and a unit (e.g. salt).
- Two members rate the same recipe and both ratings count. A repeated rating by the same member replaces their previous one.
- A rating outside 1 to 5 and a recipe with missing required details are refused by both the FE and the BE.
- With more recipes than the page size, the list can be paged through without a recipe missing or repeating. Changing the page size changes the number of cards.
- Recipes of one household cannot be viewed, rated, edited or deleted from another, even when someone knows their ID.

## Decisions

1. **Rating.** Each member has one rating per recipe and can change it. The card and the detail show the average and the number of ratings, the detail also shows the member's own rating. A recipe without ratings is marked as unrated.
2. **Card.** It shows the name, labels, difficulty, number of portions and average rating.
3. **Order and page size.** The newest recipes come first by default. The user can sort by name, date of creation or rating and switch the direction. Unrated recipes are last in both directions. The page size can be 12, 24 or 48, the default is 12.
4. **Required details.** Name, number of portions (a whole number of at least 1), difficulty and at least one ingredient with a name. Labels, preparation steps and notes are optional.
5. **Deleting.** It requires a confirmation, is permanent and also deletes the ratings.
6. **Amount of an ingredient.** A number and a unit, not free text, because the planned recalculation of portions and the shopping list need to add amounts up. Both can be left out. The units are a fixed list in the BE configuration (`application.yaml`).
7. **Preparation steps.** A separate field, not a part of the notes.
8. **A member who leaves the household.** Their recipes stay with their name and their ratings still count. When they get access again, they can edit and delete their recipes again.
9. **Labels.** Nothing is offered in a household without labels. The user can type any label, it is then stored and offered to the whole household.
10. **Administrator.** Can edit and delete any recipe of the household.
