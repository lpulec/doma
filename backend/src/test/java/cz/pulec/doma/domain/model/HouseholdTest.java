package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HouseholdTest {

	private final UserAccount petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
	private final UserAccount jana = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
	private final Member invitedJana = Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER,
			"jana@example.com");

	@Test
	@DisplayName("The one where Petra creates a household and is its only member, an administrator with access.")
	void founderIsAdministratorWithAccess() {
		var household = Household.found("Novákovi", petra, "Petra");

		assertThat(household.name()).isEqualTo("Novákovi");
		assertThat(household.members()).singleElement()
				.usingRecursiveComparison()
				.ignoringFields("id")
				.isEqualTo(new Member(null, Optional.of(petra.id()), "Petra", MemberType.ADULT,
						MemberRole.ADMIN, Optional.of("petra@example.com"), MemberAccess.ACCEPTED));
	}

	@Test
	@DisplayName("The one where Petra adds Tomáš with an e-mail and he is an invited member without access.")
	void addedMemberWithEmailIsInvited() {
		var household = Household.found("Novákovi", petra, "Petra");
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");

		var extended = household.add(tomas);

		assertThat(extended.id()).isEqualTo(household.id());
		assertThat(extended.members()).containsExactly(household.members().getFirst(), tomas);
		assertThat(tomas.access()).isEqualTo(MemberAccess.INVITED);
		assertThat(tomas.userId()).isEmpty();
	}

	@Test
	@DisplayName("The one where Jana accepts the invitation, gets access and the other members stay as they were.")
	void acceptedInvitationLinksMemberToAccount() {
		var invitedTomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		var household = Household.found("Novákovi", petra, "Petra").add(invitedJana).add(invitedTomas);

		var accepted = household.acceptInvitation(invitedJana.id(), jana);

		var janaWithAccess = new Member(invitedJana.id(), Optional.of(jana.id()), "Jana", MemberType.ADULT,
				MemberRole.MEMBER, Optional.of("jana@example.com"), MemberAccess.ACCEPTED);
		assertThat(accepted).isEqualTo(new Household(household.id(), "Novákovi",
				List.of(household.members().getFirst(), janaWithAccess, invitedTomas)));
	}

	@Test
	@DisplayName("The one where someone with a different e-mail accepts Jana's invitation and does not find it.")
	void differentEmailCannotAcceptInvitation() {
		var stranger = new UserAccount(UUID.randomUUID(), "stranger@example.com", "google-stranger");
		var household = Household.found("Novákovi", petra, "Petra").add(invitedJana);

		assertThatThrownBy(() -> household.acceptInvitation(invitedJana.id(), stranger))
				.isInstanceOf(InvitationNotFoundException.class);
	}

	@Test
	@DisplayName("The one where Jana accepts the same invitation a second time and does not find it any more.")
	void acceptedInvitationCannotBeAcceptedAgain() {
		var accepted = Household.found("Novákovi", petra, "Petra")
				.add(invitedJana)
				.acceptInvitation(invitedJana.id(), jana);

		assertThatThrownBy(() -> accepted.acceptInvitation(invitedJana.id(), jana))
				.isInstanceOf(InvitationNotFoundException.class);
	}

	@Test
	@DisplayName("The one where Jana declines the invitation and stays in the list as declined, without access.")
	void declinedInvitationKeepsMemberWithoutAccess() {
		var household = Household.found("Novákovi", petra, "Petra").add(invitedJana);

		var declined = household.declineInvitation(invitedJana.id(), jana);

		var declinedJana = new Member(invitedJana.id(), Optional.empty(), "Jana", MemberType.ADULT,
				MemberRole.MEMBER, Optional.of("jana@example.com"), MemberAccess.DECLINED);
		assertThat(declined).isEqualTo(new Household(household.id(), "Novákovi",
				List.of(household.members().getFirst(), declinedJana)));
		assertThat(declined.isAccessibleTo(jana.id())).isFalse();
	}

	@Test
	@DisplayName("The one where Petra removes Tomáš and the other members stay as they were.")
	void removedMemberIsNoLongerInHousehold() {
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		var household = Household.found("Novákovi", petra, "Petra").add(tomas).add(invitedJana);

		var reduced = household.remove(tomas.id());

		assertThat(reduced).isEqualTo(new Household(household.id(), "Novákovi",
				List.of(household.members().getFirst(), invitedJana)));
	}

	@Test
	@DisplayName("The one where Petra removes a member of another household through her own and does not find them.")
	void memberOfAnotherHouseholdCannotBeRemoved() {
		var household = Household.found("Novákovi", petra, "Petra").add(invitedJana);
		var stranger = Household.found("Dvořákovi", jana, "Jana").members().getFirst();

		assertThatThrownBy(() -> household.remove(stranger.id())).isInstanceOf(MemberNotFoundException.class);
	}

	@Test
	@DisplayName("The one where Petra is the only administrator and cannot remove herself.")
	void lastAdministratorCannotBeRemoved() {
		var household = Household.found("Novákovi", petra, "Petra").add(invitedJana);
		var petraEntryId = household.members().getFirst().id();

		assertThatThrownBy(() -> household.remove(petraEntryId)).isInstanceOf(LastAdministratorException.class);
	}

	@Test
	@DisplayName("The one where Petra cannot remove herself because the other administrator has not accepted yet.")
	void invitedAdministratorDoesNotReplaceLastOne() {
		var household = Household.found("Novákovi", petra, "Petra")
				.add(Member.added("Jana", MemberType.ADULT, MemberRole.ADMIN, "jana@example.com"));
		var petraEntryId = household.members().getFirst().id();

		assertThatThrownBy(() -> household.remove(petraEntryId)).isInstanceOf(LastAdministratorException.class);
	}

	@Test
	@DisplayName("The one where Petra changes Jana's name and role and she keeps her access.")
	void updatedMemberKeepsAccess() {
		var household = householdWithJana();

		var updated = household.update(invitedJana.id(),
				new MemberDetails("Janička", MemberType.ADULT, MemberRole.ADMIN, "jana@example.com"));

		assertThat(updated.members()).containsExactly(household.members().getFirst(),
				new Member(invitedJana.id(), Optional.of(jana.id()), "Janička", MemberType.ADULT, MemberRole.ADMIN,
						Optional.of("jana@example.com"), MemberAccess.ACCEPTED));
	}

	@Test
	@DisplayName("The one where Petra is the only administrator and cannot change her role to member.")
	void lastAdministratorCannotLoseRole() {
		var household = Household.found("Novákovi", petra, "Petra").add(invitedJana);
		var petraEntryId = household.members().getFirst().id();
		var asMember = new MemberDetails("Petra", MemberType.ADULT, MemberRole.MEMBER, "petra@example.com");

		assertThatThrownBy(() -> household.update(petraEntryId, asMember))
				.isInstanceOf(LastAdministratorException.class);
	}

	@Test
	@DisplayName("The one where Petra changes Jana's e-mail and she loses access and is invited to the new address.")
	void changedEmailRevokesAccess() {
		var household = householdWithJana();

		var updated = household.update(invitedJana.id(),
				new MemberDetails("Jana", MemberType.ADULT, MemberRole.MEMBER, "jana@new.cz"));

		assertThat(updated.members()).containsExactly(household.members().getFirst(),
				new Member(invitedJana.id(), Optional.empty(), "Jana", MemberType.ADULT, MemberRole.MEMBER,
						Optional.of("jana@new.cz"), MemberAccess.INVITED));
	}

	@Test
	@DisplayName("The one where Petra changes only the letter case of Jana's e-mail and Jana keeps her access.")
	void letterCaseOfEmailDoesNotRevokeAccess() {
		var household = householdWithJana();

		var updated = household.update(invitedJana.id(),
				new MemberDetails("Jana", MemberType.ADULT, MemberRole.MEMBER, "Jana@Example.com"));

		assertThat(updated).isEqualTo(household);
	}

	@Test
	@DisplayName("The one where Petra adds Tomáš with an e-mail that Jana already has in the household.")
	void memberWithUsedEmailCannotBeAdded() {
		var household = householdWithJana();
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "jana@example.com");

		assertThatThrownBy(() -> household.add(tomas)).isInstanceOf(EmailAlreadyUsedException.class);
	}

	@Test
	@DisplayName("The one where Petra changes Tomáš's e-mail to one that Jana already has in the household.")
	void emailCannotBeChangedToUsedOne() {
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		var household = householdWithJana().add(tomas);
		var withJanasEmail = new MemberDetails("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "Jana@example.com");

		assertThatThrownBy(() -> household.update(tomas.id(), withJanasEmail))
				.isInstanceOf(EmailAlreadyUsedException.class);
	}

	@Test
	@DisplayName("The one where Petra adds two children without an e-mail and both are in the household.")
	void childrenWithoutEmailCanBeAdded() {
		var alex = Member.added("Alex", MemberType.CHILD, MemberRole.MEMBER, null);
		var ema = Member.added("Ema", MemberType.CHILD, MemberRole.MEMBER, null);
		var withAlex = householdWithJana().add(alex);

		assertThatCode(() -> withAlex.add(ema)).doesNotThrowAnyException();
		assertThat(withAlex.add(ema).members()).endsWith(alex, ema);
	}

	/** Petra's household with Jana, who has accepted the invitation. */
	private Household householdWithJana() {
		return Household.found("Novákovi", petra, "Petra")
				.add(invitedJana)
				.acceptInvitation(invitedJana.id(), jana);
	}

}
