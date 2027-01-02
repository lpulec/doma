package cz.pulec.doma.domain.model;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Says which ingredient of the recipe is wrong and in which of its properties. */
@Getter
@Accessors(fluent = true)
public class InvalidIngredientException extends RuntimeException {

	private final int index;
	private final String property;

	public InvalidIngredientException(int index, String property) {
		super("Ingredient %d has an invalid %s.".formatted(index, property));
		this.index = index;
		this.property = property;
	}

}
