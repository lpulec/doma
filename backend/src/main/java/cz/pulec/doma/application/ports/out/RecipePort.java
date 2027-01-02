package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipePage;
import java.util.Optional;
import java.util.UUID;

public interface RecipePort {

	void save(Recipe recipe);

	Optional<Recipe> findById(UUID householdId, UUID recipeId);

	void delete(UUID householdId, UUID recipeId);

	/** Changes the stored name of the author in all their recipes in the household, not the recipes' version. */
	void renameAuthor(UUID householdId, UUID authorId, String authorName);

	boolean exists(UUID householdId, UUID recipeId);

	/** The newest recipes come first. */
	RecipePage findPage(UUID householdId, int page, int size, RecipeOrder order);

}
