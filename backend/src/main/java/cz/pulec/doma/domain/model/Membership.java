package cz.pulec.doma.domain.model;

import java.util.Objects;
import java.util.UUID;

/** A household the user has access to, with their own entry in it. */
public record Membership(UUID householdId, String householdName, Member member) {

	public Membership {
		Objects.requireNonNull(householdId, "householdId");
		Objects.requireNonNull(householdName, "householdName");
		Objects.requireNonNull(member, "member");
	}

}
