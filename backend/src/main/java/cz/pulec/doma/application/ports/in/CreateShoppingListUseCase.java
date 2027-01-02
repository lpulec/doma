package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.ShoppingList;
import java.util.List;
import java.util.UUID;

public interface CreateShoppingListUseCase {

	ShoppingList createShoppingList(UUID userId, UUID householdId, String name, List<Ingredient> items);

	/** The same ingredients of the recipes are added up. A repeated recipe counts once. */
	ShoppingList createFromRecipes(UUID userId, UUID householdId, String name, List<UUID> recipeIds);

	/** As from the recipes of the plans. A repeated plan counts once, a recipe of two plans counts twice. */
	ShoppingList createFromMealPlans(UUID userId, UUID householdId, String name, List<UUID> mealPlanIds);

}
