package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.UserAccount;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
class RecipeRatingPersistenceAdapterIT {

	@Autowired
	private RecipeRatingPersistenceAdapter adapter;

	@Autowired
	private RecipePersistenceAdapter recipeAdapter;

	@Autowired
	private HouseholdPersistenceAdapter householdAdapter;

	@Autowired
	private UserAccountPersistenceAdapter userAccountAdapter;

	private UUID petra;
	private UUID tomas;
	private UUID recipeId;

	@BeforeEach
	void saveRecipe() {
		var founder = saveAccount();
		petra = founder.id();
		tomas = saveAccount().id();
		var household = Household.found("Novákovi", founder, "Petra");
		householdAdapter.save(household);
		var details = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(),
				List.of(new Ingredient("flour", Optional.empty(), Optional.empty())), Optional.empty(),
				Optional.empty());
		recipeId = UUID.randomUUID();
		recipeAdapter.save(new Recipe(recipeId, household.id(), petra, "Petra", details, Instant.now()));
	}

	@Test
	@DisplayName("The one where Tomáš gives 5 and Petra 4, and the average is 4.5 from 2 ratings.")
	void ratingsAreAveraged() {
		adapter.save(recipeId, tomas, 5);
		adapter.save(recipeId, petra, 4);

		var rating = adapter.find(recipeId, petra);

		assertThat(rating.count()).isEqualTo(2);
		assertThat(rating.average()).hasValueSatisfying(
				average -> assertThat(average).isEqualByComparingTo(new BigDecimal("4.5")));
	}

	@Test
	@DisplayName("The one where Tomáš changes his 5 to 3, and the average is 3.5, still from 2 ratings.")
	void repeatedRatingReplacesThePreviousOne() {
		adapter.save(recipeId, tomas, 5);
		adapter.save(recipeId, petra, 4);

		assertThatCode(() -> adapter.save(recipeId, tomas, 3)).doesNotThrowAnyException();

		var rating = adapter.find(recipeId, petra);
		assertThat(rating.count()).isEqualTo(2);
		assertThat(rating.average()).hasValueSatisfying(
				average -> assertThat(average).isEqualByComparingTo(new BigDecimal("3.5")));
	}

	@Test
	@DisplayName("The one where each member is told their own stars, and none before they rate.")
	void ownStarsOfTheAskingMember() {
		adapter.save(recipeId, tomas, 5);

		assertThat(adapter.find(recipeId, tomas).own()).contains(5);
		assertThat(adapter.find(recipeId, petra).own()).isEmpty();
	}

	@Test
	@DisplayName("The one where the recipe was deleted in the meantime and rating it behaves as not found.")
	void ratingDeletedRecipeIsNotFound() {
		assertThatThrownBy(() -> adapter.save(UUID.randomUUID(), tomas, 5)).isInstanceOf(NotFoundException.class);
	}

	private UserAccount saveAccount() {
		var id = UUID.randomUUID();
		var account = new UserAccount(id, id + "@example.com", id.toString());
		userAccountAdapter.save(account);
		return account;
	}

}
