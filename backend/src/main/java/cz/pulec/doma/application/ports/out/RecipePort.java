package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipePage;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface RecipePort {

	void save(Recipe recipe);

	Optional<Recipe> findById(UUID householdId, UUID recipeId);

	void delete(UUID householdId, UUID recipeId);

	/** Changes the stored name of the author in all their recipes in the household, not the recipes' version. */
	void renameAuthor(UUID householdId, UUID authorId, String authorName);

	/** The names of those of the recipes which the household has, by their ID. */
	Map<UUID, String> findNames(UUID householdId, Collection<UUID> recipeIds);

	/** The ingredients of those of the recipes which the household has, by their ID. */
	Map<UUID, List<Ingredient>> findIngredients(UUID householdId, Collection<UUID> recipeIds);

	boolean exists(UUID householdId, UUID recipeId);

	/** The newest recipes come first. */
	RecipePage findPage(UUID householdId, int page, int size, RecipeOrder order);

}
