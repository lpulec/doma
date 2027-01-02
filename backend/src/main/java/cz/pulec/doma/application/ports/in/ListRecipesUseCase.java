package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipePage;
import java.util.UUID;

public interface ListRecipesUseCase {

	RecipePage listRecipes(UUID userId, UUID householdId, int page, int size, RecipeOrder order);

}
