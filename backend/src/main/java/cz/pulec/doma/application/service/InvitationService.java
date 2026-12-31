package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.AcceptInvitationUseCase;
import cz.pulec.doma.application.ports.in.DeclineInvitationUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.InvitationNotFoundException;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InvitationService implements AcceptInvitationUseCase, DeclineInvitationUseCase {

	private final HouseholdPort householdPort;
	private final UserAccountPort userAccountPort;

	public InvitationService(HouseholdPort householdPort, UserAccountPort userAccountPort) {
		this.householdPort = Objects.requireNonNull(householdPort, "householdPort");
		this.userAccountPort = Objects.requireNonNull(userAccountPort, "userAccountPort");
	}

	@Override
	public Membership acceptInvitation(UUID userId, UUID invitationId) {
		if (householdPort.findMembership(Objects.requireNonNull(userId, "userId")).isPresent()) {
			throw new AlreadyInHouseholdException();
		}
		var household = householdOf(invitationId).acceptInvitation(invitationId, accountOf(userId));
		householdPort.save(household);
		return household.membershipOf(userId);
	}

	@Override
	public void declineInvitation(UUID userId, UUID invitationId) {
		householdPort.save(householdOf(invitationId).declineInvitation(invitationId, accountOf(userId)));
	}

	private Household householdOf(UUID invitationId) {
		return householdPort.findByInvitation(Objects.requireNonNull(invitationId, "invitationId"))
				.orElseThrow(InvitationNotFoundException::new);
	}

	private UserAccount accountOf(UUID userId) {
		return userAccountPort.findById(Objects.requireNonNull(userId, "userId"))
				.orElseThrow(AccountNotFoundException::new);
	}

}
