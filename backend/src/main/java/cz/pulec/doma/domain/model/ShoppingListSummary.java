package cz.pulec.doma.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** A shopping list as it is listed, without its items. */
public record ShoppingListSummary(UUID id, String name, String authorName, Instant createdAt,
		Optional<String> updatedByName) {

	public ShoppingListSummary {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(authorName, "authorName");
		Objects.requireNonNull(createdAt, "createdAt");
		Objects.requireNonNull(updatedByName, "updatedByName");
	}

}
