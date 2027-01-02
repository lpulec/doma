package cz.pulec.doma.domain.model;

import java.util.Objects;
import java.util.UUID;

/** A recipe of a meal plan with its current name. */
public record MealPlanRecipe(UUID id, String name) {

	public MealPlanRecipe {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(name, "name");
	}

}
