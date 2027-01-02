package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.RecipeDeletedException;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.MealPlanRecipe;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.UserAccount;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
class MealPlanPersistenceAdapterIT {

	@Autowired
	private MealPlanPersistenceAdapter adapter;

	@Autowired
	private RecipePersistenceAdapter recipeAdapter;

	@Autowired
	private HouseholdPersistenceAdapter householdAdapter;

	@Autowired
	private UserAccountPersistenceAdapter userAccountAdapter;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	@DisplayName("The one where a saved plan is found with its recipes in order, but only by its own household.")
	void savedPlanIsFoundByItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var gulas = saveRecipe(household, petra, "Guláš");
		var palacinky = saveRecipe(household, petra, "Palačinky");
		// Neither alphabetical nor the order in which the recipes were saved.
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1",
				List.of(palacinky, gulas), Instant.parse("2027-01-02T10:00:00Z"));

		adapter.save(plan);
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.findAll(household.id())).containsExactly(plan);
		assertThat(adapter.findAll(UUID.randomUUID())).isEmpty();
	}

	@Test
	@DisplayName("The one where the plans of a household are listed from the newest.")
	void plansAreListedNewestFirst() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var gulas = saveRecipe(household, petra, "Guláš");
		// Saved neither from the oldest nor from the newest.
		for (var day : List.of(2, 3, 1)) {
			adapter.save(new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden " + day,
					List.of(gulas), Instant.parse("2027-01-0%dT10:00:00Z".formatted(day))));
		}
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.findAll(household.id())).extracting(MealPlan::name)
				.containsExactly("Týden 3", "Týden 2", "Týden 1");
	}

	@Test
	@DisplayName("The one where one plan is found by its ID, but only by its own household.")
	void onePlanIsFoundByItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var gulas = saveRecipe(household, petra, "Guláš");
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1", List.of(gulas),
				Instant.parse("2027-01-02T10:00:00Z"));

		adapter.save(plan);
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.find(household.id(), plan.id())).contains(plan);
		assertThat(adapter.find(UUID.randomUUID(), plan.id())).isEmpty();
	}

	@Test
	@DisplayName("The one where a changed plan replaces the stored one.")
	void savedPlanIsChangedInPlace() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var gulas = saveRecipe(household, petra, "Guláš");
		var palacinky = saveRecipe(household, petra, "Palačinky");
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1", List.of(gulas),
				Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(plan);
		entityManager.flush();
		entityManager.clear();
		var changed = new MealPlan(plan.id(), household.id(), petra.id(), "Petra", "Týden 2",
				List.of(palacinky, gulas), plan.createdAt());

		assertThatCode(() -> {
			adapter.save(changed);
			entityManager.flush();
		}).doesNotThrowAnyException();
		entityManager.clear();

		assertThat(adapter.findAll(household.id())).containsExactly(changed);
	}

	@Test
	@DisplayName("The one where the later of two simultaneous changes of a plan is refused.")
	// Without the test transaction, so that the two changes really are two transactions.
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void laterOfTwoSimultaneousChangesIsRefused() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var gulas = saveRecipe(household, petra, "Guláš");
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1", List.of(gulas),
				Instant.parse("2027-01-02T10:00:00Z"));
		inNewTransaction(() -> adapter.save(plan));

		assertThatThrownBy(() -> inNewTransaction(() -> {
			var seenByPetra = adapter.find(household.id(), plan.id()).orElseThrow();
			inNewTransaction(() -> adapter.save(renamed(plan, "Týden 2")));

			adapter.save(renamed(seenByPetra, "Týden 3"));
		})).isInstanceOf(ConcurrentChangeException.class);

		inNewTransaction(() -> assertThat(adapter.findAll(household.id())).extracting(MealPlan::name)
				.containsExactly("Týden 2"));
	}

	@Test
	@DisplayName("The one where a plan is deleted by its own household only.")
	void planIsDeletedByItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var gulas = saveRecipe(household, petra, "Guláš");
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1", List.of(gulas),
				Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(plan);
		entityManager.clear();

		adapter.delete(UUID.randomUUID(), plan.id());
		entityManager.flush();
		assertThat(adapter.find(household.id(), plan.id())).contains(plan);

		adapter.delete(household.id(), plan.id());
		entityManager.flush();
		entityManager.clear();
		assertThat(adapter.find(household.id(), plan.id())).isEmpty();
	}

	@Test
	@DisplayName("The one where the recipes of chosen plans are read in their order, of the household only.")
	void recipeIdsAreFoundForPlansOfTheHousehold() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var otherHousehold = saveHousehold(saveAccount());
		var gulas = saveRecipe(household, petra, "Guláš");
		var palacinky = saveRecipe(household, petra, "Palačinky");
		var foreignRecipe = saveRecipe(otherHousehold, petra, "Svíčková");
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1",
				List.of(palacinky, gulas), Instant.parse("2027-01-02T10:00:00Z"));
		var foreign = new MealPlan(UUID.randomUUID(), otherHousehold.id(), petra.id(), "Petra", "Týden 1",
				List.of(foreignRecipe), Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(plan);
		adapter.save(foreign);
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.findRecipeIds(household.id(), List.of(plan.id(), foreign.id())))
				.containsOnly(entry(plan.id(), List.of(palacinky.id(), gulas.id())));
	}

	@Test
	@DisplayName("The one where a renamed author is shown under the new name in their plans.")
	void authorIsRenamedInTheirPlans() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1", List.of(),
				Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(plan);
		entityManager.flush();

		adapter.renameAuthor(UUID.randomUUID(), petra.id(), "Cizí");
		adapter.renameAuthor(household.id(), petra.id(), "Péťa");
		entityManager.clear();

		assertThat(adapter.find(household.id(), plan.id()).orElseThrow().authorName()).isEqualTo("Péťa");
	}

	@Test
	@DisplayName("The one where a recipe is deleted while a plan with it is being saved.")
	void planWithARecipeDeletedMeanwhileIsRefused() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var deleted = new MealPlanRecipe(UUID.randomUUID(), "Guláš");
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1",
				List.of(deleted), Instant.parse("2027-01-02T10:00:00Z"));

		assertThatExceptionOfType(RecipeDeletedException.class).isThrownBy(() -> adapter.save(plan));
	}

	@Test
	@DisplayName("The one where a plan is changed while it is being deleted.")
	void deletionOfAPlanChangedMeanwhileIsRefused() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var plan = new MealPlan(UUID.randomUUID(), household.id(), petra.id(), "Petra", "Týden 1", List.of(),
				Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(plan);
		entityManager.flush();
		entityManager.clear();
		adapter.find(household.id(), plan.id());
		// Stands for the change of another request, which the loaded entity does not know about.
		entityManager.getEntityManager()
				.createNativeQuery("update meal_plan set version = version + 1")
				.executeUpdate();

		assertThatExceptionOfType(ConcurrentChangeException.class)
				.isThrownBy(() -> adapter.delete(household.id(), plan.id()));
	}

	private void inNewTransaction(Runnable action) {
		var transaction = new TransactionTemplate(transactionManager);
		transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		transaction.executeWithoutResult(status -> action.run());
	}

	private static MealPlan renamed(MealPlan plan, String name) {
		return new MealPlan(plan.id(), plan.householdId(), plan.authorId(), plan.authorName(), name, plan.recipes(),
				plan.createdAt());
	}

	private UserAccount saveAccount() {
		var id = UUID.randomUUID();
		var account = new UserAccount(id, id + "@example.com", id.toString());
		userAccountAdapter.save(account);
		return account;
	}

	private Household saveHousehold(UserAccount founder) {
		var household = Household.found("Novákovi", founder, "Petra");
		householdAdapter.save(household);
		return household;
	}

	private MealPlanRecipe saveRecipe(Household household, UserAccount author, String name) {
		var details = new RecipeDetails(name, 4, Difficulty.LOW, List.of(),
				List.of(new Ingredient("flour", Optional.empty(), Optional.empty())), Optional.empty(),
				Optional.empty());
		var recipe = new Recipe(UUID.randomUUID(), household.id(), author.id(), "Petra", details, Instant.now());
		recipeAdapter.save(recipe);
		return new MealPlanRecipe(recipe.id(), name);
	}

}
