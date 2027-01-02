package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.RecipeView;
import java.util.UUID;

public interface GetRecipeUseCase {

	RecipeView getRecipe(UUID userId, UUID householdId, UUID recipeId);

}
