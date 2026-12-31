package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.GetCurrentUserUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.CurrentUser;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CurrentUserService implements GetCurrentUserUseCase {

	private final UserAccountPort userAccountPort;
	private final HouseholdPort householdPort;

	public CurrentUserService(UserAccountPort userAccountPort, HouseholdPort householdPort) {
		this.userAccountPort = Objects.requireNonNull(userAccountPort, "userAccountPort");
		this.householdPort = Objects.requireNonNull(householdPort, "householdPort");
	}

	@Override
	public Optional<CurrentUser> getCurrentUser(UUID userId) {
		return userAccountPort.findById(Objects.requireNonNull(userId, "userId"))
				.map(account -> new CurrentUser(account, householdPort.findMembership(account.id()),
						householdPort.findPendingInvitations(account.email())));
	}

}
