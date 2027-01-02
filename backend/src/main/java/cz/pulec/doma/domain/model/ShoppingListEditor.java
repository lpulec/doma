package cz.pulec.doma.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Who changed a list, with the name they have in the household. */
public record ShoppingListEditor(UUID userId, String name) {

	public ShoppingListEditor {
		Objects.requireNonNull(userId, "userId");
		Objects.requireNonNull(name, "name");
	}

}
