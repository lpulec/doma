package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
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
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AdministratorRequiredException;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberAccess;
import cz.pulec.doma.domain.model.MemberDetails;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HouseholdServiceTest {

	private final HouseholdPort householdPort = mock(HouseholdPort.class);
	private final UserAccountPort userAccountPort = mock(UserAccountPort.class);
	private final RecipePort recipePort = mock(RecipePort.class);
	private final MealPlanPort mealPlanPort = mock(MealPlanPort.class);
	private final ShoppingListPort shoppingListPort = mock(ShoppingListPort.class);
	private final UserAccount petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
	private final Household household = Household.found("Novákovi", petra, "Petra");
	private final HouseholdService service = new HouseholdService(householdPort, userAccountPort,
			recipePort, mealPlanPort, shoppingListPort);

	@Test
	@DisplayName("The one where Petra creates a household and it is saved with her as the founder.")
	void createdHouseholdIsSavedWithFounder() {
		given(userAccountPort.findById(petra.id())).willReturn(Optional.of(petra));

		var created = service.createHousehold(petra.id(), "Novákovi", "Petra");

		assertThat(created.name()).isEqualTo("Novákovi");
		assertThat(created.members()).extracting(Member::userId, Member::name)
				.containsExactly(tuple(Optional.of(petra.id()), "Petra"));
		verify(householdPort).save(created);
	}

	@Test
	@DisplayName("The one where Petra's account no longer exists and she cannot create a household.")
	void deletedAccountCannotCreateHousehold() {
		given(userAccountPort.findById(petra.id())).willReturn(Optional.empty());

		assertThatThrownBy(() -> service.createHousehold(petra.id(), "Novákovi", "Petra"))
				.isInstanceOf(AccountNotFoundException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Petra already has a household and cannot create another one.")
	void userWithHouseholdCannotCreateAnother() {
		given(userAccountPort.findById(petra.id())).willReturn(Optional.of(petra));
		given(householdPort.findMembership(petra.id())).willReturn(
				Optional.of(new Membership(household.id(), "Novákovi", household.members().getFirst())));

		assertThatThrownBy(() -> service.createHousehold(petra.id(), "Dvořákovi", "Petra"))
				.isInstanceOf(AlreadyInHouseholdException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Jana has only a pending invitation and finds no such household.")
	void invitedUserDoesNotSeeHousehold() {
		var janaId = UUID.randomUUID();
		var withInvitedJana = household
				.add(Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER, "jana@example.com"));
		given(householdPort.findById(household.id())).willReturn(Optional.of(withInvitedJana));

		assertThatThrownBy(() -> service.getHousehold(janaId, household.id()))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	@DisplayName("The one where Petra adds Tomáš and the household is saved with him.")
	void addedMemberIsSavedInHousehold() {
		given(householdPort.findById(household.id())).willReturn(Optional.of(household));

		var tomas = service.addMember(petra.id(), household.id(), adult("Tomáš", "tomas@example.com"));

		assertThat(tomas.name()).isEqualTo("Tomáš");
		assertThat(tomas.type()).isEqualTo(MemberType.ADULT);
		assertThat(tomas.role()).isEqualTo(MemberRole.MEMBER);
		assertThat(tomas.email()).hasValue("tomas@example.com");
		verify(householdPort).save(household.add(tomas));
	}

	@Test
	@DisplayName("The one where the administrator of another household adds a member and finds no such household.")
	void outsiderCannotAddMember() {
		given(householdPort.findById(household.id())).willReturn(Optional.of(household));
		var outsiderId = UUID.randomUUID();

		assertThatThrownBy(() -> service.addMember(outsiderId, household.id(), adult("Tomáš", "tomas@example.com")))
				.isInstanceOf(NotFoundException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Tomáš has access but is not an administrator and cannot add a member.")
	void memberWhoIsNotAdministratorCannotAddMember() {
		var tomasId = UUID.randomUUID();
		var withTomas = householdWithMember(tomasId);
		given(householdPort.findById(withTomas.id())).willReturn(Optional.of(withTomas));

		assertThatThrownBy(() -> service.addMember(tomasId, withTomas.id(), adult("Jana", "jana@example.com")))
				.isInstanceOf(AdministratorRequiredException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Tomáš has access but is not an administrator and cannot remove Petra.")
	void memberWhoIsNotAdministratorCannotRemoveMember() {
		var tomasId = UUID.randomUUID();
		var withTomas = householdWithMember(tomasId);
		given(householdPort.findById(withTomas.id())).willReturn(Optional.of(withTomas));
		var petraEntryId = withTomas.members().getFirst().id();

		assertThatThrownBy(() -> service.removeMember(tomasId, withTomas.id(), petraEntryId))
				.isInstanceOf(AdministratorRequiredException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Petra removes Tomáš and the household is saved without him.")
	void administratorRemovesMember() {
		var withTomas = householdWithMember(UUID.randomUUID());
		given(householdPort.findById(withTomas.id())).willReturn(Optional.of(withTomas));
		var petraId = withTomas.members().getFirst().userId().orElseThrow();

		service.removeMember(petraId, withTomas.id(), withTomas.members().getLast().id());

		verify(householdPort).save(household);
	}

	@Test
	@DisplayName("The one where Tomáš has access but is not an administrator and cannot edit Petra.")
	void memberWhoIsNotAdministratorCannotUpdateMember() {
		var tomasId = UUID.randomUUID();
		var withTomas = householdWithMember(tomasId);
		given(householdPort.findById(withTomas.id())).willReturn(Optional.of(withTomas));
		var petraEntryId = withTomas.members().getFirst().id();

		assertThatThrownBy(() -> service.updateMember(tomasId, withTomas.id(), petraEntryId,
				adult("Petruše", "petra@example.com")))
				.isInstanceOf(AdministratorRequiredException.class);

		verify(householdPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where Petra renames Tomáš, the household is saved with the change and he is returned.")
	void updatedMemberIsSavedInHousehold() {
		var withTomas = householdWithMember(UUID.randomUUID());
		given(householdPort.findById(withTomas.id())).willReturn(Optional.of(withTomas));
		var petraId = withTomas.members().getFirst().userId().orElseThrow();
		var tomas = withTomas.members().getLast();

		var updated = service.updateMember(petraId, withTomas.id(), tomas.id(), adult("Tom", "tomas@example.com"));

		assertThat(updated).isEqualTo(new Member(tomas.id(), tomas.userId(), "Tom", MemberType.ADULT,
				MemberRole.MEMBER, Optional.of("tomas@example.com"), MemberAccess.ACCEPTED));
		verify(householdPort).save(new Household(withTomas.id(), "Novákovi",
				List.of(withTomas.members().getFirst(), updated)));
	}

	@Test
	@DisplayName("The one where Petra renames Tomáš and his recipes get the new name.")
	void renamedMemberIsRenamedInTheirRecipes() {
		var tomasId = UUID.randomUUID();
		var withTomas = householdWithMember(tomasId);
		given(householdPort.findById(withTomas.id())).willReturn(Optional.of(withTomas));

		service.updateMember(petra.id(), withTomas.id(), withTomas.members().getLast().id(),
				adult("Tomáš Novák", "tomas@example.com"));

		verify(recipePort).renameAuthor(withTomas.id(), tomasId, "Tomáš Novák");
		verify(mealPlanPort).renameAuthor(withTomas.id(), tomasId, "Tomáš Novák");
		verify(shoppingListPort).renameMember(withTomas.id(), tomasId, "Tomáš Novák");
	}

	private static MemberDetails adult(String name, String email) {
		return new MemberDetails(name, MemberType.ADULT, MemberRole.MEMBER, email);
	}

	/** Petra's household with Tomáš, who has accepted the invitation and is not an administrator. */
	private Household householdWithMember(UUID tomasId) {
		return household.add(new Member(UUID.randomUUID(), Optional.of(tomasId), "Tomáš", MemberType.ADULT,
				MemberRole.MEMBER, Optional.of("tomas@example.com"), MemberAccess.ACCEPTED));
	}

}
