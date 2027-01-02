package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.Rating;
import java.util.UUID;

public interface RecipeRatingPort {

	/** Replaces the previous rating of the user. */
	void save(UUID recipeId, UUID userId, int stars);

	Rating find(UUID recipeId, UUID userId);

}
