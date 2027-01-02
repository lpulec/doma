package cz.pulec.doma.domain.model;

import java.util.Objects;

/** The list added up from the chosen recipes or plans would be over the limits of items or amounts. */
public class ShoppingListTooLargeException extends RuntimeException {

	/** What the list was to be created from. */
	public enum Source {
		RECIPES, MEAL_PLANS
	}

	private final Source source;

	public ShoppingListTooLargeException(Source source) {
		super("The shopping list would be too large.");
		this.source = Objects.requireNonNull(source, "source");
	}

	public Source source() {
		return source;
	}

}
