# Doma: assignment for the Stravování (meals) area

This area is part of the Doma application. The common rules of the household and users, the navigation and the purpose of the application are described in [spec.md](spec.md).

## 1. Purpose of the area

**Stravování** helps the family plan lunches and dinners. It keeps the family recipes, suggests a meal plan for 3, 7 or 14 days and prepares a shopping list for it with an approximate cost of the shopping.

**It solves these problems:**
- repeatedly deciding what to cook,
- the same meals all the time,
- forgotten ingredients and needlessly buying what is already at home.

**Goals:**
- A meal plan for a week including the shopping list is created within 5 minutes.
- If there are enough recipes, meals do not repeat within the planned period.
- The shopping list is convenient to use right in the shop.

## 2. Typical flow

1. The family creates a household and enters its members.
2. They add recipes and rate them.
3. They choose the period and the preparation difficulty and have a meal plan recommended.
4. They adjust the meal plan to their taste.
5. They check the number of diners.
6. They create a shopping list, mark what they have at home and check the cost estimate.
7. In the shop they buy and check off items.
8. After the meal they adjust the rating if needed.

## 3. Recipes and ratings

- A recipe can be added, edited, retired, searched for and filtered, among other things by difficulty and preparation time.
- A recipe contains a name, number of portions, ingredients with an amount and unit, instructions, preparation time, preparation difficulty, main ingredient, tags and a photo.
- Difficulty has three levels: **easy, medium and hard**. It is set by the person entering the recipe.
- Each recipe states whether it is suitable for lunch, for dinner, or for both.
- Every member can rate a recipe with 1 to 5 stars, the average is shown.

## 4. Meal plan

- The user chooses the start date and the length of the period: 3, 7 or 14 days.
- Lunches and dinners are planned, one recipe for each of them.
- It is possible to mark when there is no cooking (e.g. weekday lunches at work and at school).
- **Preparation difficulty:** before the recommendation, one or more levels can be selected, separately for weekdays and for the weekend. All are selected by default. For a specific meal the choice can be changed and the meal suggested again.
- The application recommends the whole period in one step and shows for each meal why it was chosen.
- The user can swap a meal, choose it manually, lock it and have the rest suggested again.
- **Cooking for two days:** a recipe takes the same meal on two consecutive days (e.g. lunch on Saturday and Sunday) and the ingredients are calculated for both. The day of cooking decides the difficulty.
- Saved meal plans serve as a history that shows when a meal was last cooked.

## 5. Recommendation rules

**The automatic recommendation always follows these:**
1. The recipe matches the meal type (lunch or dinner).
2. The recipe matches the chosen difficulty.
3. The recipe does not repeat within the period, except for cooking for two days.
4. Retired recipes are not offered.

Any recipe that is not retired can be chosen manually.

**The application prefers:**
- better rated recipes,
- meals that have not been cooked for a long time,
- variety: the same main ingredient neither at lunch and dinner on the same day nor on two consecutive days,
- recipes with a shorter preparation on weekdays.

**New recipes:** an unrated recipe is treated as average (3.5 stars). If there are enough rated recipes, at most 2 unrated ones are suggested per week.

**Repeated suggestion:** a new recommendation offers a different combination of meals.

**Too few recipes:** without repetition and cooking for two days, up to 6 recipes are needed for 3 days, 14 for a week and 28 for 14 days. If only recipes of the chosen difficulty are missing, the application first asks whether it may add another level. Otherwise it spreads the repetitions as far apart as possible and points it out.

## 6. Diners and portions

- The default number of portions is based on the composition of the household: an adult is 1 portion, a child ½ portion. Example: 2 adults and 2 children are 3 portions.
- Before shopping, the number of adults and children can be adjusted, either for the whole period or only for a specific meal (e.g. a visit).
- The adjustment applies only to the given meal plan and does not change the composition of the household.
- The amount of ingredients from the recipe is recalculated to the actual number of portions.

## 7. Shopping list

### Creation
- The list is created from the meal plan for the whole chosen period.
- Identical ingredients are added up.
- Different units are added up if they can be converted (e.g. g and kg), otherwise they stay separate.
- Ingredients counted in pieces (e.g. eggs) are rounded up.
- An ingredient under different forms of its name (rajče, rajčata) is listed only once.

### Adjustments
- The amount of an item can be changed, and the item can be deleted or checked off.
- A custom item can be added, even one unrelated to recipes (e.g. toiletries).
- **„Mám doma“** (I have it at home) excludes an item from the list, it can be returned.
- **Staples** (salt, pepper, oil…) are excluded automatically and shown separately. The household edits their overview.

### After a change of the meal plan
- The list is recalculated and keeps manual adjustments, custom items and the „mám doma“ choices.
- If the required amount of a „mám doma“ item increases, the application points it out.

### In the shop
- The list is shared within the household and can be used on mobile even without a signal.
- Items are checked off directly in the application. Checking off can be undone and bought items are separated from the remaining ones.

### Estimate of the shopping cost
- Artificial intelligence estimates the price of the individual items and of the whole shopping in Kč.
- The estimate is based on common packages that need to be bought.
- „Mám doma“ items and staples are not included.
- After a change of the list the estimate is updated.
- The price is marked as **approximate**, it is not based on the current prices of a specific shop.
- If the estimate is missing for some item, the application states it next to the total price. The list works even without the estimate.

## 8. Nutritional information

- A recipe shows, per portion for an adult: energy, protein, carbohydrates (of which sugars), fat (of which saturates), fibre and salt.
- The values are automatically estimated by artificial intelligence from the ingredients and are marked as an **estimate**.
- The values can be overwritten manually. Manually edited ones are not recalculated without a confirmation.
- If the estimate is not available right away, the recipe can be saved and the values are filled in later.

## 9. MVP acceptance criteria

- [ ] With enough recipes, a meal plan for 3, 7 or 14 days has no unwanted repetition.
- [ ] The meal plan contains both lunches and dinners and respects the slots where there is no cooking.
- [ ] The automatic recommendation respects the chosen difficulty and uses another level only with the user's consent.
- [ ] The number of portions matches the composition of the household and can be adjusted before shopping.
- [ ] The shopping list correctly adds up ingredients according to the number of portions.
- [ ] Manual adjustments and „mám doma“ choices remain even after the list is recalculated.
- [ ] Items can be checked off in the shop even without a signal.
- [ ] The shopping list shows the approximate cost of the shopping in Kč and updates it after a change of items.
- [ ] A recipe shows an estimate of nutritional values, which can be edited manually.

## 10. Recommended additional features of Stravování

### I recommend including first
- **Importing a recipe from a URL, text or photo** with a review before saving. It will make filling the application with recipes much easier.
- **A live shared shopping list**, when two people are shopping in the shop at once.
- **A prompt to rate after the meal** and a clear cooking history.

### Further extensions
- Allergies and diets.
- Planning breakfasts and snacks.
- "Cook from what is at home" and using up leftovers.
- Voting and wishes of family members.
- **Sorting the list by the route through the shop:** artificial intelligence assigns a category to each ingredient (e.g. vegetables, bakery, dairy products) and the list is sorted by category for the shortest possible route through the shop. The order of categories can be adjusted to a favourite shop.
- **Connection to Rohlik.cz:** a basket is prepared from the shopping list. The user checks the selected products and confirms and pays for the order on Rohlík.
- Taking the seasonality of ingredients into account.
- Stock with amounts and expiry dates, barcode scanning.
- Weekly nutritional overview.
- Cooking mode (large font, display that stays on, timers).
- Printing the meal plan and transferring it to a calendar.

### Not planned for now
- Public sharing of recipes.
- Orders from e-shops other than Rohlik.cz.
- Dietary or health advice.
