package cz.pulec.doma.domain.model;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Says which of the chosen recipes cannot be used, by its position among them. */
@Getter
@Accessors(fluent = true)
public class UnavailableRecipeException extends RuntimeException {

	private final int index;

	public UnavailableRecipeException(int index) {
		super("The recipe %d cannot be used.".formatted(index));
		this.index = index;
	}

}
