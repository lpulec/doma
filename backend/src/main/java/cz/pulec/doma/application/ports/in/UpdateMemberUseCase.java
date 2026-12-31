package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberDetails;
import java.util.UUID;

public interface UpdateMemberUseCase {

	/**
	 * Throws HouseholdNotFoundException when the user has no access to the household and AdministratorRequiredException
	 * when they are not its administrator.
	 */
	Member updateMember(UUID userId, UUID householdId, UUID memberId, MemberDetails details);

}
