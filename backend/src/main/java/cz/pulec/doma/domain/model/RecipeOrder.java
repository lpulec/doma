package cz.pulec.doma.domain.model;

import java.util.Objects;

/** How the list of recipes is sorted. */
public record RecipeOrder(Key key, boolean ascending) {

	public enum Key {
		NAME, CREATED, RATING
	}

	public RecipeOrder {
		Objects.requireNonNull(key, "key");
	}

}
