package cz.pulec.doma.application.ports.in;

import java.util.UUID;

public interface RemoveMemberUseCase {

	/**
	 * Throws HouseholdNotFoundException when the user has no access to the household and AdministratorRequiredException
	 * when they are not its administrator.
	 */
	void removeMember(UUID userId, UUID householdId, UUID memberId);

}
