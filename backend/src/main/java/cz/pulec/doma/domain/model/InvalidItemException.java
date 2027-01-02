package cz.pulec.doma.domain.model;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Says which item of the shopping list is wrong and in which of its properties. */
@Getter
@Accessors(fluent = true)
public class InvalidItemException extends RuntimeException {

	private final int index;
	private final String property;

	public InvalidItemException(int index, String property) {
		super("Item %d has an invalid %s.".formatted(index, property));
		this.index = index;
		this.property = property;
	}

}
