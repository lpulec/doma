package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.EmailAlreadyUsedException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Invitation;
import cz.pulec.doma.domain.model.LastAdministratorException;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberDetails;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@DataJpaTest(includeFilters = @Filter(type = FilterType.REGEX,
		pattern = "cz\\.pulec\\.doma\\.adapters\\.out\\.persistence\\..*"))
@Import(TestcontainersConfiguration.class)
class HouseholdPersistenceAdapterIT {

	@Autowired
	private HouseholdPersistenceAdapter adapter;

	@Autowired
	private UserAccountPersistenceAdapter userAccountAdapter;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	@DisplayName("The one where a saved household is stored with its founder.")
	void savedHouseholdIsStoredWithFounder() {
		var petra = saveAccount("petra");
		var household = Household.found("Novákovi", petra, "Petra");

		adapter.save(household);
		flushAndClear();

		var stored = entityManager.find(HouseholdEntity.class, household.id());
		assertThat(stored).isNotNull();
		assertThat(stored.getName()).isEqualTo("Novákovi");
		assertThat(stored.getMembers()).singleElement()
				.usingRecursiveComparison()
				.ignoringFields("userId", "email", "version")
				.isEqualTo(household.members().getFirst());
		assertThat(stored.getMembers().getFirst().getUserId()).isEqualTo(petra.id());
		assertThat(stored.getMembers().getFirst().getEmail()).isEqualTo(petra.email());
	}

	@Test
	@DisplayName("The one where Tomáš is added to a saved household and it is loaded with both members.")
	void householdWithAddedMemberIsLoaded() {
		var petra = saveAccount("petra");
		var household = Household.found("Novákovi", petra, "Petra");
		adapter.save(household);
		flushAndClear();
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");

		adapter.save(household.add(tomas));
		flushAndClear();

		var loaded = adapter.findById(household.id()).orElseThrow(() -> new AssertionError("Household not found"));
		assertThat(loaded.name()).isEqualTo("Novákovi");
		assertThat(loaded.members()).containsExactlyInAnyOrder(household.members().getFirst(), tomas);
	}

	@Test
	@DisplayName("The one where Petra removes Tomáš and he is not in the household when it is loaded again.")
	void removedMemberIsDeleted() {
		var petra = saveAccount("petra");
		var household = Household.found("Novákovi", petra, "Petra");
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		var withTomas = household.add(tomas);
		adapter.save(withTomas);
		flushAndClear();

		adapter.save(withTomas.remove(tomas.id()));
		flushAndClear();

		assertThat(adapter.findById(household.id())).contains(household);
	}

	@Test
	@DisplayName("The one where Jana's pending invitation to Novákovi is found by her e-mail.")
	void pendingInvitationIsFoundByEmail() {
		var petra = saveAccount("petra");
		var jana = saveAccount("jana");
		var invitedJana = Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER, "jana@example.com");
		var invitedTomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		var novakovi = Household.found("Novákovi", petra, "Petra").add(invitedJana).add(invitedTomas);
		adapter.save(novakovi);
		// Jana's entry in her own household has the same e-mail, but it is not an invitation.
		adapter.save(Household.found("Dvořákovi", jana, "Jana"));
		flushAndClear();

		var invitations = adapter.findPendingInvitations("jana@example.com");

		assertThat(invitations).containsExactly(new Invitation(invitedJana.id(), novakovi.id(), "Novákovi"));
	}

	@Test
	@DisplayName("The one where the household Novákovi is found by Jana's invitation, with all its members.")
	void householdIsFoundByInvitation() {
		var petra = saveAccount("petra");
		var eva = saveAccount("eva");
		var invitedJana = Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER, "jana@example.com");
		var novakovi = Household.found("Novákovi", petra, "Petra").add(invitedJana);
		adapter.save(novakovi);
		adapter.save(Household.found("Dvořákovi", eva, "Eva"));
		flushAndClear();

		var found = adapter.findByInvitation(invitedJana.id());

		assertThat(found).hasValueSatisfying(household -> {
			assertThat(household.id()).isEqualTo(novakovi.id());
			assertThat(household.members()).containsExactlyInAnyOrderElementsOf(novakovi.members());
		});
	}

	@Test
	@DisplayName("The one where Petra's household Novákovi is found by her account, with her own entry.")
	void membershipIsFoundByAccount() {
		var petra = saveAccount("petra");
		var jana = saveAccount("jana");
		var founded = Household.found("Novákovi", petra, "Petra");
		adapter.save(founded.add(Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com")));
		adapter.save(Household.found("Dvořákovi", jana, "Jana"));
		flushAndClear();

		var membership = adapter.findMembership(petra.id());

		assertThat(membership).contains(new Membership(founded.id(), "Novákovi", founded.members().getFirst()));
	}

	@Test
	@DisplayName("The one where Petra creates two households at the same moment and the later one is refused.")
	void secondHouseholdCreatedInMeantimeIsRefused() {
		var petra = saveAccount("petra");
		adapter.save(Household.found("Novákovi", petra, "Petra"));
		var second = Household.found("Dvořákovi", petra, "Petra");

		assertThatThrownBy(() -> adapter.save(second)).isInstanceOf(AlreadyInHouseholdException.class);
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	@DisplayName("The one where the last two administrators remove each other at the same moment and the later one is "
			+ "refused.")
	void lastAdministratorsCannotRemoveEachOther() {
		// Two real transactions are committed here, so these people must not appear in the other tests.
		var petra = saveAccount("petra-simultaneous");
		var jana = saveAccount("jana-simultaneous");
		var invitedJana = Member.added("Jana", MemberType.ADULT, MemberRole.ADMIN, jana.email());
		var household = Household.found("Novákovi", petra, "Petra")
				.add(invitedJana)
				.acceptInvitation(invitedJana.id(), jana);
		var petraEntryId = household.members().getFirst().id();
		adapter.save(household);

		assertThatThrownBy(() -> inNewTransaction(() -> {
			var seenByJana = adapter.findById(household.id()).orElseThrow();
			inNewTransaction(() -> adapter.save(
					adapter.findById(household.id()).orElseThrow().remove(invitedJana.id())));
			adapter.save(seenByJana.remove(petraEntryId));
		})).isInstanceOf(LastAdministratorException.class);

		assertThat(adapter.findMembership(petra.id())).isPresent();
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	@DisplayName("The one where Petra adds two people with one e-mail at the same moment and the later is refused.")
	void sameEmailAddedInMeantimeIsRefused() {
		// Two real transactions are committed here, so these people must not appear in the other tests.
		var petra = saveAccount("petra-same-email");
		var household = Household.found("Novákovi", petra, "Petra");
		adapter.save(household);
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "shared-email@example.com");
		var jana = Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER, "shared-email@example.com");

		assertThatThrownBy(() -> inNewTransaction(() -> {
			var withoutTomas = adapter.findById(household.id()).orElseThrow();
			inNewTransaction(() -> adapter.save(adapter.findById(household.id()).orElseThrow().add(tomas)));

			adapter.save(withoutTomas.add(jana));
		})).isInstanceOf(EmailAlreadyUsedException.class);

		inNewTransaction(() -> assertThat(adapter.findById(household.id()).orElseThrow().members())
				.contains(tomas).doesNotContain(jana));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	@DisplayName("The one where Tomáš accepts the invitation while Petra is renaming him and her later change is "
			+ "refused.")
	void sameMemberChangedInMeantimeIsRefused() {
		// Two real transactions are committed here, so these people must not appear in the other tests.
		var petra = saveAccount("petra-renaming");
		var tomas = saveAccount("tomas-renamed");
		var invitedTomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, tomas.email());
		var household = Household.found("Novákovi", petra, "Petra").add(invitedTomas);
		adapter.save(household);
		var renamed = new MemberDetails("Tom", MemberType.ADULT, MemberRole.MEMBER, tomas.email());

		assertThatThrownBy(() -> inNewTransaction(() -> {
			var seenByPetra = adapter.findById(household.id()).orElseThrow();
			inNewTransaction(() -> adapter.save(adapter.findById(household.id()).orElseThrow()
					.acceptInvitation(invitedTomas.id(), tomas)));

			adapter.save(seenByPetra.update(invitedTomas.id(), renamed));
		})).isInstanceOf(ConcurrentChangeException.class);

		assertThat(adapter.findMembership(tomas.id())).isPresent();
	}

	private void inNewTransaction(Runnable action) {
		var transaction = new TransactionTemplate(transactionManager);
		transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		transaction.executeWithoutResult(status -> action.run());
	}

	private UserAccount saveAccount(String name) {
		var account = new UserAccount(UUID.randomUUID(), name + "@example.com", "google-" + name);
		userAccountAdapter.save(account);
		return account;
	}

	/** Without this the queries would return cached entities instead of the stored rows. */
	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

}
