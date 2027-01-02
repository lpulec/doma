package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

@DataJpaTest(includeFilters = @Filter(type = FilterType.REGEX,
		pattern = "cz\\.pulec\\.doma\\.adapters\\.out\\.persistence\\..*"))
@Import(TestcontainersConfiguration.class)
class LabelPersistenceAdapterIT {

	@Autowired
	private LabelPersistenceAdapter adapter;

	@Autowired
	private HouseholdPersistenceAdapter householdAdapter;

	@Autowired
	private UserAccountPersistenceAdapter userAccountAdapter;

	@Test
	@DisplayName("The one where stored labels are listed by name, but only for their own household.")
	void storedLabelsAreListedForTheirHousehold() {
		var householdId = saveHousehold();

		adapter.store(householdId, List.of("Na gril", "Dezert", "Čína"));

		assertThat(adapter.findNames(householdId)).containsExactly("Čína", "Dezert", "Na gril");
		assertThat(adapter.findNames(saveHousehold())).isEmpty();
	}

	@Test
	@DisplayName("The one where „na gril“ is stored after „Na gril“ and the first spelling is used.")
	void firstSpellingWins() {
		var householdId = saveHousehold();
		adapter.store(householdId, List.of("Na gril"));

		var stored = adapter.store(householdId, List.of("na gril", "Dezert"));

		assertThat(stored).containsExactly("Na gril", "Dezert");
		assertThat(adapter.findNames(householdId)).containsExactly("Dezert", "Na gril");
	}

	private UUID saveHousehold() {
		var id = UUID.randomUUID();
		var founder = new UserAccount(id, id + "@example.com", id.toString());
		userAccountAdapter.save(founder);
		var household = Household.found("Novákovi", founder, "Petra");
		householdAdapter.save(household);
		return household.id();
	}

}
