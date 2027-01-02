package cz.pulec.doma.domain.model;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** What an item of a list should be after an edit. An item without an ID is a new one. */
public record ShoppingListItemEdit(Optional<UUID> id, Ingredient ingredient) {

	public ShoppingListItemEdit {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(ingredient, "ingredient");
	}

}
