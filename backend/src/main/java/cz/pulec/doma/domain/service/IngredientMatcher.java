package cz.pulec.doma.domain.service;

import java.util.Locale;

/**
 * Decides whether two names mean the same ingredient. This is the only place to change when names are to be
 * matched in a smarter way.
 */
public class IngredientMatcher {

	/** Names with the same key mean the same ingredient. */
	public String keyOf(String name) {
		return name.strip().toLowerCase(Locale.ROOT);
	}

}
