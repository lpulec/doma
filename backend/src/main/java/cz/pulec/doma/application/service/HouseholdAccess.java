package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import java.util.UUID;

/** A household the user has no access to looks the same as one that does not exist. */
final class HouseholdAccess {

	private HouseholdAccess() {
	}

	static Membership require(HouseholdPort householdPort, UUID userId, UUID householdId) {
		return householdPort.findMembership(userId)
				.filter(membership -> membership.householdId().equals(householdId))
				.orElseThrow(NotFoundException::new);
	}

}
