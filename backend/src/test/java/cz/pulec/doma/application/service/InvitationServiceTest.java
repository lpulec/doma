package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.application.ports.out.ShoppingListPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberAccess;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InvitationServiceTest {

	private final HouseholdPort householdPort = mock(HouseholdPort.class);
	private final UserAccountPort userAccountPort = mock(UserAccountPort.class);
	private final RecipePort recipePort = mock(RecipePort.class);
	private final MealPlanPort mealPlanPort = mock(MealPlanPort.class);
	private final ShoppingListPort shoppingListPort = mock(ShoppingListPort.class);
	private final UserAccount jana = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
	private final UserAccount petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
	private final Member invitedJana = Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER,
			"jana@example.com");
	private final Household novakovi = Household.found("Novákovi", petra, "Petra").add(invitedJana);
	private final InvitationService service = new InvitationService(householdPort, userAccountPort,
			recipePort, mealPlanPort, shoppingListPort);

	@Test
	@DisplayName("The one where Jana accepts the invitation and the household is saved with her access.")
	void acceptedInvitationIsSavedAndMembershipReturned() {
		given(userAccountPort.findById(jana.id())).willReturn(Optional.of(jana));
		given(householdPort.findByInvitation(invitedJana.id())).willReturn(Optional.of(novakovi));

		var membership = service.acceptInvitation(jana.id(), invitedJana.id());

		var janaWithAccess = new Member(invitedJana.id(), Optional.of(jana.id()), "Jana", MemberType.ADULT,
				MemberRole.MEMBER, Optional.of("jana@example.com"), MemberAccess.ACCEPTED);
		assertThat(membership).isEqualTo(new Membership(novakovi.id(), "Novákovi", janaWithAccess));
		verify(householdPort).save(new Household(novakovi.id(), "Novákovi",
				List.of(novakovi.members().getFirst(), janaWithAccess)));
	}

	@Test
	@DisplayName("The one where Jana accepts under a new name and her older recipes get it.")
	void acceptedMemberIsRenamedInTheirRecipes() {
		given(userAccountPort.findById(jana.id())).willReturn(Optional.of(jana));
		given(householdPort.findByInvitation(invitedJana.id())).willReturn(Optional.of(novakovi));

		service.acceptInvitation(jana.id(), invitedJana.id());

		verify(recipePort).renameAuthor(novakovi.id(), jana.id(), "Jana");
		verify(mealPlanPort).renameAuthor(novakovi.id(), jana.id(), "Jana");
		verify(shoppingListPort).renameMember(novakovi.id(), jana.id(), "Jana");
	}

	@Test
	@DisplayName("The one where Jana already has a household, wants to accept an invitation and is refused.")
	void userWithHouseholdCannotAcceptInvitation() {
		var dvorakovi = Household.found("Dvořákovi", jana, "Jana");
		given(householdPort.findMembership(jana.id())).willReturn(
				Optional.of(new Membership(dvorakovi.id(), "Dvořákovi", dvorakovi.members().getFirst())));

		assertThatThrownBy(() -> service.acceptInvitation(jana.id(), UUID.randomUUID()))
				.isInstanceOf(AlreadyInHouseholdException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Jana declines the invitation and the household is saved with her as declined.")
	void declinedInvitationIsSaved() {
		given(userAccountPort.findById(jana.id())).willReturn(Optional.of(jana));
		given(householdPort.findByInvitation(invitedJana.id())).willReturn(Optional.of(novakovi));

		service.declineInvitation(jana.id(), invitedJana.id());

		var declinedJana = new Member(invitedJana.id(), Optional.empty(), "Jana", MemberType.ADULT,
				MemberRole.MEMBER, Optional.of("jana@example.com"), MemberAccess.DECLINED);
		verify(householdPort).save(new Household(novakovi.id(), "Novákovi",
				List.of(novakovi.members().getFirst(), declinedJana)));
	}

}
