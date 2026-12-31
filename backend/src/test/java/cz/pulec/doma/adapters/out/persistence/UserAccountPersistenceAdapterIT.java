package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.SignInRejectedException;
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

@DataJpaTest(includeFilters = @Filter(type = FilterType.REGEX,
		pattern = "cz\\.pulec\\.doma\\.adapters\\.out\\.persistence\\..*"))
@Import(TestcontainersConfiguration.class)
class UserAccountPersistenceAdapterIT {

	@Autowired
	private UserAccountPersistenceAdapter adapter;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	@DisplayName("The one where a saved account is found by its Google account and by its e-mail.")
	void savedAccountIsFound() {
		var account = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");

		adapter.save(account);
		// Without this the queries would return the cached entity instead of the stored row.
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.findByGoogleSubject("google-jana")).contains(account);
		assertThat(adapter.findByEmail("jana@example.com")).contains(account);
	}

	@Test
	@DisplayName("The one where another person signs in with the same e-mail at the same moment and is rejected.")
	void emailTakenInMeantimeIsRejected() {
		adapter.save(new UserAccount(UUID.randomUUID(), "jana@example.com", "google-first"));
		var second = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-second");

		assertThatThrownBy(() -> adapter.save(second)).isInstanceOf(SignInRejectedException.class);
	}

}
