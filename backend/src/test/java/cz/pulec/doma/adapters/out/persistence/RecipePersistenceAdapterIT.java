package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.assertThatCode;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipeSummary;
import cz.pulec.doma.domain.model.UserAccount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
class RecipePersistenceAdapterIT {

	private static final RecipeOrder NEWEST_FIRST = new RecipeOrder(RecipeOrder.Key.CREATED, false);

	@Autowired
	private RecipePersistenceAdapter adapter;

	@Autowired
	private HouseholdPersistenceAdapter householdAdapter;

	@Autowired
	private UserAccountPersistenceAdapter userAccountAdapter;

	@Autowired
	private LabelPersistenceAdapter labelAdapter;

	@Autowired
	private RecipeRatingPersistenceAdapter ratingAdapter;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	@DisplayName("The one where a saved recipe is loaded with all its details, but only by its own household.")
	void savedRecipeIsLoadedByItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var recipe = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));

		adapter.save(recipe);
		flushAndClear();

		assertThat(adapter.findById(household.id(), recipe.id())).hasValueSatisfying(loaded -> assertThat(loaded)
				.usingRecursiveComparison()
				.withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
				.isEqualTo(recipe));
		assertThat(adapter.findById(UUID.randomUUID(), recipe.id())).isEmpty();
	}

	@Test
	@DisplayName("The one where the pages have only the recipes of the household, the newest first.")
	void pageHasRecipesOfHouseholdNewestFirst() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var older = recipe(household, petra, "Čočka", Instant.parse("2027-01-01T10:00:00Z"));
		var newer = recipe(household, petra, "Dort", Instant.parse("2027-01-02T10:00:00Z"));
		var jana = saveAccount();
		adapter.save(older);
		adapter.save(newer);
		adapter.save(recipe(saveHousehold(jana), jana, "Cuketa", Instant.parse("2027-01-03T10:00:00Z")));
		flushAndClear();

		var first = adapter.findPage(household.id(), 0, 1, NEWEST_FIRST);
		var second = adapter.findPage(household.id(), 1, 1, NEWEST_FIRST);

		assertThat(first.items()).containsExactly(new RecipeSummary(newer.id(), "Dort", Difficulty.HIGH, 4));
		assertThat(second.items()).extracting(RecipeSummary::id).containsExactly(older.id());
		assertThat(first.totalItems()).isEqualTo(2);
	}

	@Test
	@DisplayName("The one where a recipe exists for its own household, but not for another one.")
	void recipeExistsForItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var recipe = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));
		adapter.save(recipe);
		flushAndClear();

		assertThat(adapter.exists(household.id(), recipe.id())).isTrue();
		assertThat(adapter.exists(UUID.randomUUID(), recipe.id())).isFalse();
	}

	@Test
	@DisplayName("The one where only the names of the household's own recipes are found among the asked ones.")
	void namesAreFoundForRecipesOfTheHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var createdAt = Instant.parse("2027-01-01T10:00:00Z");
		var gulas = recipe(household, petra, "Guláš", createdAt);
		var notAsked = recipe(household, petra, "Dort", createdAt);
		var karel = saveAccount();
		var ofOtherHousehold = recipe(saveHousehold(karel), karel, "Cuketa", createdAt);
		adapter.save(gulas);
		adapter.save(notAsked);
		adapter.save(ofOtherHousehold);
		flushAndClear();

		var names = adapter.findNames(household.id(), List.of(gulas.id(), ofOtherHousehold.id(), UUID.randomUUID()));

		assertThat(names).containsExactly(entry(gulas.id(), "Guláš"));
	}

	@Test
	@DisplayName("The one where ingredients are read for the recipes of the household only, in their order.")
	void ingredientsAreFoundForRecipesOfTheHousehold() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var otherHousehold = saveHousehold(saveAccount());
		var svickova = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));
		var foreign = recipe(otherHousehold, petra, "Guláš", Instant.parse("2027-01-01T10:00:00Z"));
		adapter.save(svickova);
		adapter.save(foreign);
		flushAndClear();

		var ingredients = adapter.findIngredients(household.id(), List.of(svickova.id(), foreign.id()));

		assertThat(ingredients).containsOnlyKeys(svickova.id());
		assertThat(ingredients.get(svickova.id())).extracting(Ingredient::name)
				.containsExactlyElementsOf(svickova.details().ingredients().stream().map(Ingredient::name).toList());
	}

	@Test
	@DisplayName("The one where an edited recipe replaces the saved one, but keeps the name of who added it.")
	void savingAgainReplacesTheRecipe() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var recipe = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));
		adapter.save(recipe);
		flushAndClear();
		var loaded = adapter.findById(household.id(), recipe.id()).orElseThrow();
		var details = new RecipeDetails("Guláš", 6, Difficulty.HIGH, List.of(),
				List.of(new Ingredient("beef", Optional.empty(), Optional.empty())), Optional.empty(),
				Optional.of("Better the next day."));

		assertThatCode(() -> {
			adapter.save(new Recipe(loaded.id(), household.id(), petra.id(), "Someone else", details,
					loaded.createdAt()));
			flushAndClear();
		}).doesNotThrowAnyException();

		assertThat(adapter.findById(household.id(), recipe.id())).hasValueSatisfying(edited -> {
			assertThat(edited.details()).isEqualTo(details);
			assertThat(edited.authorName()).isEqualTo("Petra");
		});
	}

	@Test
	@DisplayName("The one where a recipe is deleted, but only by its own household.")
	void recipeIsDeletedByItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var recipe = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));
		adapter.save(recipe);
		flushAndClear();

		adapter.delete(UUID.randomUUID(), recipe.id());
		flushAndClear();
		assertThat(adapter.exists(household.id(), recipe.id())).isTrue();

		adapter.delete(household.id(), recipe.id());
		flushAndClear();
		assertThat(adapter.exists(household.id(), recipe.id())).isFalse();
	}

	@Test
	@DisplayName("The one where a rename changes only the recipes of that author in that household.")
	void authorIsRenamedInTheirRecipesOfTheHouseholdOnly() {
		var petra = saveAccount();
		var tomas = saveAccount();
		var household = saveHousehold(petra);
		var otherHousehold = saveHousehold(saveAccount());
		var createdAt = Instant.parse("2027-01-01T10:00:00Z");
		var renamed = recipe(household, tomas, "Svíčková", createdAt);
		var ofOtherAuthor = recipe(household, petra, "Dort", createdAt);
		var ofOtherHousehold = recipe(otherHousehold, tomas, "Cuketa", createdAt);
		adapter.save(renamed);
		adapter.save(ofOtherAuthor);
		adapter.save(ofOtherHousehold);
		flushAndClear();

		adapter.renameAuthor(household.id(), tomas.id(), "Tomáš Novák");
		flushAndClear();

		assertThat(adapter.findById(household.id(), renamed.id())).map(Recipe::authorName)
				.hasValue("Tomáš Novák");
		assertThat(adapter.findById(household.id(), ofOtherAuthor.id())).map(Recipe::authorName).hasValue("Petra");
		assertThat(adapter.findById(otherHousehold.id(), ofOtherHousehold.id())).map(Recipe::authorName)
				.hasValue("Petra");
		assertThat(entityManager.find(RecipeEntity.class, renamed.id()).getVersion()).isZero();
	}

	@Test
	@DisplayName("The one where a recipe keeps its labels and editing replaces them.")
	void recipeIsSavedWithItsLabels() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var recipe = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));
		labelAdapter.store(household.id(), List.of("Oběd", "Na gril", "Dezert"));

		adapter.save(withLabels(recipe, "Oběd", "Na gril"));
		flushAndClear();
		assertThat(labelsOf(recipe)).containsExactly("Na gril", "Oběd");

		adapter.save(withLabels(recipe, "Dezert", "Na gril"));
		flushAndClear();
		assertThat(labelsOf(recipe)).containsExactly("Dezert", "Na gril");
	}

	@Test
	@DisplayName("The one where each card of the list carries the labels of its recipe, sorted by name.")
	void pageCarriesTheLabelsOfEachRecipe() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		labelAdapter.store(household.id(), List.of("Oběd", "Dezert", "Česká"));
		var chleb = recipe(household, petra, "Chléb", Instant.parse("2027-01-01T10:00:00Z"));
		var gulas = recipe(household, petra, "Guláš", Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(chleb);
		adapter.save(withLabels(gulas, "Oběd", "Dezert", "Česká"));
		flushAndClear();

		var page = adapter.findPage(household.id(), 0, 12, NEWEST_FIRST);

		assertThat(page.items()).extracting(RecipeSummary::name, RecipeSummary::labels).containsExactly(
				tuple("Guláš", List.of("Česká", "Dezert", "Oběd")),
				tuple("Chléb", List.of()));
	}

	@Test
	@DisplayName("The one where each card carries the average and the number of ratings of its recipe.")
	void pageCarriesTheRatingOfEachRecipe() {
		var petra = saveAccount();
		var tomas = saveAccount();
		var household = saveHousehold(petra);
		var chleb = recipe(household, petra, "Chléb", Instant.parse("2027-01-01T10:00:00Z"));
		var gulas = recipe(household, petra, "Guláš", Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(chleb);
		adapter.save(gulas);
		ratingAdapter.save(gulas.id(), petra.id(), 4);
		ratingAdapter.save(gulas.id(), tomas.id(), 5);

		var page = adapter.findPage(household.id(), 0, 12, NEWEST_FIRST);

		assertThat(page.totalItems()).isEqualTo(2);
		assertThat(page.items()).extracting(RecipeSummary::name, card -> card.rating().count(),
				card -> card.rating().average().map(average -> average.setScale(1, RoundingMode.HALF_UP)))
				.containsExactly(
						tuple("Guláš", 2, Optional.of(new BigDecimal("4.5"))),
						tuple("Chléb", 0, Optional.empty()));
	}

	@ParameterizedTest(name = "{0} ascending={1}")
	@CsvSource({
			"NAME, true, Cuketa|Čočka|Dort",
			"NAME, false, Dort|Čočka|Cuketa",
			"CREATED, true, Čočka|Dort|Cuketa",
			"CREATED, false, Cuketa|Dort|Čočka",
			"RATING, false, Dort|Čočka|Cuketa",
			"RATING, true, Čočka|Dort|Cuketa"})
	@DisplayName("The one where the list is sorted as chosen, names in Czech order and unrated recipes last.")
	void pageIsSortedAsChosen(RecipeOrder.Key key, boolean ascending, String names) {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		// Added in this order: Čočka rated 2, Dort rated 5 and Cuketa, which nobody rated.
		var cocka = recipe(household, petra, "Čočka", Instant.parse("2027-01-01T10:00:00Z"));
		var dort = recipe(household, petra, "Dort", Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(cocka);
		adapter.save(dort);
		adapter.save(recipe(household, petra, "Cuketa", Instant.parse("2027-01-03T10:00:00Z")));
		ratingAdapter.save(cocka.id(), petra.id(), 2);
		ratingAdapter.save(dort.id(), petra.id(), 5);

		var page = adapter.findPage(household.id(), 0, 12, new RecipeOrder(key, ascending));

		assertThat(page.items()).extracting(RecipeSummary::name).containsExactly(names.split("\\|"));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	@DisplayName("The one where two people change a recipe at the same moment and the later change is refused.")
	void laterOfTwoSimultaneousChangesIsRefused() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var recipe = recipe(household, petra, "Svíčková", Instant.parse("2027-01-01T10:00:00Z"));
		inNewTransaction(() -> adapter.save(recipe));

		assertThatThrownBy(() -> inNewTransaction(() -> {
			var seenByPetra = adapter.findById(household.id(), recipe.id()).orElseThrow();
			inNewTransaction(() -> adapter.save(renamed(
					adapter.findById(household.id(), recipe.id()).orElseThrow(), "Guláš")));

			adapter.save(renamed(seenByPetra, "Dort"));
		})).isInstanceOf(ConcurrentChangeException.class);

		inNewTransaction(() -> assertThat(adapter.findById(household.id(), recipe.id()).orElseThrow().details().name())
				.isEqualTo("Guláš"));
	}

	private void inNewTransaction(Runnable action) {
		var transaction = new TransactionTemplate(transactionManager);
		transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		transaction.executeWithoutResult(status -> action.run());
	}

	private static Recipe renamed(Recipe recipe, String name) {
		var details = recipe.details();
		return recipe.withDetails(new RecipeDetails(name, details.portions(), details.difficulty(), details.labels(),
				details.ingredients(), details.instructions(), details.notes()));
	}

	private List<String> labelsOf(Recipe recipe) {
		return adapter.findById(recipe.householdId(), recipe.id()).orElseThrow().details().labels();
	}

	private static Recipe withLabels(Recipe recipe, String... labels) {
		var details = recipe.details();
		return recipe.withDetails(new RecipeDetails(details.name(), details.portions(), details.difficulty(),
				List.of(labels), details.ingredients(), details.instructions(), details.notes()));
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

	private static Recipe recipe(Household household, UserAccount author, String name, Instant createdAt) {
		var ingredients = List.of(
				new Ingredient("flour", Optional.of(new BigDecimal("500")), Optional.of("g")),
				new Ingredient("salt", Optional.empty(), Optional.empty()));
		var details = new RecipeDetails(name, 4, Difficulty.HIGH, List.of(), ingredients, Optional.of("Cook."),
				Optional.empty());
		return new Recipe(UUID.randomUUID(), household.id(), author.id(), "Petra", details, createdAt);
	}

	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

}
