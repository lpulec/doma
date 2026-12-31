package cz.pulec.doma.adapters.out.persistence;

import java.util.UUID;

/** Result of the membership query, without the other members of the household. */
public record MembershipRow(UUID householdId, String householdName, MemberEntity member) {
}
