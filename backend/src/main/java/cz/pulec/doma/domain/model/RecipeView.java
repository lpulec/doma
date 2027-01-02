package cz.pulec.doma.domain.model;

import java.util.Objects;

/** A recipe as a particular member sees it. */
public record RecipeView(Recipe recipe, boolean editable, Rating rating) {

	public RecipeView {
		Objects.requireNonNull(recipe, "recipe");
		Objects.requireNonNull(rating, "rating");
	}

}
