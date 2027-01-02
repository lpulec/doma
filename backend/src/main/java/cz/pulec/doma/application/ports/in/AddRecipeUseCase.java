package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeView;
import java.util.UUID;

public interface AddRecipeUseCase {

	RecipeView addRecipe(UUID userId, UUID householdId, RecipeDetails details);

}
