package cz.pulec.doma.domain.model;

import java.util.Objects;
import java.util.UUID;

/** A pending invitation to a household. Its ID is the ID of the invited member. */
public record Invitation(UUID id, UUID householdId, String householdName) {

	public Invitation {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(householdId, "householdId");
		Objects.requireNonNull(householdName, "householdName");
	}

}
