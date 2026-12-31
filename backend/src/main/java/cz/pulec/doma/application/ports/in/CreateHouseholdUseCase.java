package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Household;
import java.util.UUID;

public interface CreateHouseholdUseCase {

	/** The user becomes the administrator of the new household under the given founder name. */
	Household createHousehold(UUID userId, String name, String founderName);

}
