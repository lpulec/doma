package cz.pulec.doma.application.ports.in;

import java.util.UUID;

public interface DeleteRecipeUseCase {

	void deleteRecipe(UUID userId, UUID householdId, UUID recipeId);

}
