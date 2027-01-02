package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeView;
import java.util.UUID;

public interface UpdateRecipeUseCase {

	RecipeView updateRecipe(UUID userId, UUID householdId, UUID recipeId, RecipeDetails details);

}
