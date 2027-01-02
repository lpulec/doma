package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Rating;
import java.util.UUID;

public interface RateRecipeUseCase {

	Rating rateRecipe(UUID userId, UUID householdId, UUID recipeId, int stars);

}
