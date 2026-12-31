package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Invitation;
import cz.pulec.doma.domain.model.Membership;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdPort {

	Optional<Household> findById(UUID id);

	/** Returns the household with all its members, not only the invited one. */
	Optional<Household> findByInvitation(UUID invitationId);

	/** A user has one membership at most. */
	Optional<Membership> findMembership(UUID userId);

	List<Invitation> findPendingInvitations(String email);

	void save(Household household);

}
