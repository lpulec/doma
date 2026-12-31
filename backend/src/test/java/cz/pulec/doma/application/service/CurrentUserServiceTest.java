package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.CurrentUser;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Invitation;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CurrentUserServiceTest {

	private final UserAccountPort userAccountPort = mock(UserAccountPort.class);
	private final HouseholdPort householdPort = mock(HouseholdPort.class);
	private final CurrentUserService service = new CurrentUserService(userAccountPort, householdPort);

	@Test
	@DisplayName("The one where Jana gets her pending invitation to Novákovi together with her account.")
	void currentUserHasPendingInvitations() {
		var jana = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
		var invitation = new Invitation(UUID.randomUUID(), UUID.randomUUID(), "Novákovi");
		given(userAccountPort.findById(jana.id())).willReturn(Optional.of(jana));
		given(householdPort.findPendingInvitations("jana@example.com")).willReturn(List.of(invitation));

		var currentUser = service.getCurrentUser(jana.id());

		assertThat(currentUser).contains(new CurrentUser(jana, Optional.empty(), List.of(invitation)));
	}

	@Test
	@DisplayName("The one where Petra gets her membership in Novákovi together with her account.")
	void currentUserHasMembership() {
		var petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
		var novakovi = Household.found("Novákovi", petra, "Petra");
		var membership = new Membership(novakovi.id(), "Novákovi", novakovi.members().getFirst());
		given(userAccountPort.findById(petra.id())).willReturn(Optional.of(petra));
		given(householdPort.findMembership(petra.id())).willReturn(Optional.of(membership));

		var currentUser = service.getCurrentUser(petra.id());

		assertThat(currentUser).contains(new CurrentUser(petra, Optional.of(membership), List.of()));
	}

}
