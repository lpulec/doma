package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberDetails;
import java.util.UUID;

public interface AddMemberUseCase {

	/**
	 * Returns the new member, who is invited and has no access yet. Throws HouseholdNotFoundException when the user
	 * has no access to the household and AdministratorRequiredException when they are not its administrator.
	 */
	Member addMember(UUID userId, UUID householdId, MemberDetails details);

}
