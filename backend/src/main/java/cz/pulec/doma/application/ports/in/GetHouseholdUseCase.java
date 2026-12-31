package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Household;
import java.util.UUID;

public interface GetHouseholdUseCase {

	/** Throws HouseholdNotFoundException also when the household exists but the user has no access to it. */
	Household getHousehold(UUID userId, UUID householdId);

}
