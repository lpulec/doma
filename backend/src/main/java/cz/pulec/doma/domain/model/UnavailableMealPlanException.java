package cz.pulec.doma.domain.model;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Says which of the chosen meal plans cannot be used, by its position among them. */
@Getter
@Accessors(fluent = true)
public class UnavailableMealPlanException extends RuntimeException {

	private final int index;

	public UnavailableMealPlanException(int index) {
		super("The meal plan %d cannot be used.".formatted(index));
		this.index = index;
	}

}
