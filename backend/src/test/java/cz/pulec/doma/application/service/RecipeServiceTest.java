package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.LabelPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.application.ports.out.RecipeRatingPort;
import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.InvalidIngredientException;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberAccess;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.Rating;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeChangeForbiddenException;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeOrder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

	private static final RecipeOrder NEWEST_FIRST = new RecipeOrder(RecipeOrder.Key.CREATED, false);

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID HOUSEHOLD_ID = UUID.randomUUID();
	private static final RecipeDetails SVICKOVA = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(),
			List.of(new Ingredient("flour", Optional.empty(), Optional.empty())), Optional.empty(), Optional.empty());

	@Mock
	private HouseholdPort householdPort;
	@Mock
	private RecipePort recipePort;
	@Mock
	private LabelPort labelPort;
	@Mock
	private RecipeRatingPort ratingPort;
	@Spy
	private RecipeProperties properties = new RecipeProperties(List.of("g"));
	@InjectMocks
	private RecipeService service;

	@BeforeEach
	void recipesAreUnrated() {
		lenient().when(ratingPort.find(any(), any())).thenReturn(Rating.unrated());
	}

	static Stream<Named<Consumer<RecipeService>>> operations() {
		return Stream.of(
				Named.of("add", service -> service.addRecipe(USER_ID, HOUSEHOLD_ID, SVICKOVA)),
				Named.of("view", service -> service.getRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID())),
				Named.of("list", service -> service.listRecipes(USER_ID, HOUSEHOLD_ID, 0, 12, NEWEST_FIRST)),
				Named.of("rate", service -> service.rateRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID(), 5)),
				Named.of("edit", service -> service.updateRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID(), SVICKOVA)),
				Named.of("delete", service -> service.deleteRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID())),
				Named.of("labels", service -> service.listLabels(USER_ID, HOUSEHOLD_ID)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("operations")
	void userWithMembershipOnlyElsewhereIsRefused(Consumer<RecipeService> operation) {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(UUID.randomUUID())));

		assertThatThrownBy(() -> operation.accept(service)).isInstanceOf(NotFoundException.class);

		verifyNoInteractions(recipePort);
	}

	@Test
	void addedRecipeKeepsTheAccountAndNameOfTheMemberWhoAddedIt() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));

		var recipe = service.addRecipe(USER_ID, HOUSEHOLD_ID, SVICKOVA).recipe();

		assertThat(recipe.householdId()).isEqualTo(HOUSEHOLD_ID);
		assertThat(recipe.authorId()).isEqualTo(USER_ID);
		assertThat(recipe.authorName()).isEqualTo("Tomáš");
		assertThat(recipe.details()).isEqualTo(SVICKOVA);
		verify(recipePort).save(recipe);
	}

	@Test
	void configuredUnitsAreOfferedInTheirOrder() {
		assertThat(service.listUnits()).containsExactly("g");
	}

	@Test
	void listIsReadInTheChosenOrder() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		var order = new RecipeOrder(RecipeOrder.Key.NAME, true);

		service.listRecipes(USER_ID, HOUSEHOLD_ID, 1, 24, order);

		verify(recipePort).findPage(HOUSEHOLD_ID, 1, 24, order);
	}

	static Stream<Named<Consumer<RecipeService>>> operationsOnMissingRecipe() {
		return Stream.of(
				Named.of("view", service -> service.getRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID())),
				Named.of("rate", service -> service.rateRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID(), 5)),
				Named.of("edit", service -> service.updateRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID(), SVICKOVA)),
				Named.of("delete", service -> service.deleteRecipe(USER_ID, HOUSEHOLD_ID, UUID.randomUUID())));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("operationsOnMissingRecipe")
	void recipeThatTheHouseholdDoesNotHaveIsNotFound(Consumer<RecipeService> operation) {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));

		assertThatThrownBy(() -> operation.accept(service)).isInstanceOf(NotFoundException.class);
	}

	@Test
	void otherMemberMayNotEditTheRecipe() {
		var recipe = givenRecipeOf(UUID.randomUUID());

		assertThatThrownBy(() -> service.updateRecipe(USER_ID, HOUSEHOLD_ID, recipe.id(), SVICKOVA))
				.isInstanceOf(RecipeChangeForbiddenException.class);
	}

	@Test
	void otherMemberMayNotDeleteTheRecipe() {
		var recipe = givenRecipeOf(UUID.randomUUID());

		assertThatThrownBy(() -> service.deleteRecipe(USER_ID, HOUSEHOLD_ID, recipe.id()))
				.isInstanceOf(RecipeChangeForbiddenException.class);
	}

	@Test
	void editingReplacesTheDetailsButNotWhoAddedTheRecipeAndWhen() {
		var recipe = givenRecipeOf(USER_ID);
		var gulas = new RecipeDetails("Guláš", 6, Difficulty.HIGH, List.of(), SVICKOVA.ingredients(), Optional.empty(),
				Optional.empty());

		var edited = service.updateRecipe(USER_ID, HOUSEHOLD_ID, recipe.id(), gulas).recipe();

		assertThat(edited).isEqualTo(new Recipe(recipe.id(), HOUSEHOLD_ID, USER_ID, "Petra", gulas,
				recipe.createdAt()));
		verify(recipePort).save(edited);
	}

	@Test
	void authorDeletesTheRecipe() {
		var recipe = givenRecipeOf(USER_ID);

		service.deleteRecipe(USER_ID, HOUSEHOLD_ID, recipe.id());

		verify(recipePort).delete(HOUSEHOLD_ID, recipe.id());
	}

	@ParameterizedTest(name = "added by the user: {0}")
	@ValueSource(booleans = {true, false})
	void viewSaysWhetherTheMemberMayChangeTheRecipe(boolean addedByUser) {
		var recipe = givenRecipeOf(addedByUser ? USER_ID : UUID.randomUUID());

		assertThat(service.getRecipe(USER_ID, HOUSEHOLD_ID, recipe.id()).editable()).isEqualTo(addedByUser);
	}

	@Test
	void recipeWithUnknownUnitIsNotAdded() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));

		assertThatThrownBy(() -> service.addRecipe(USER_ID, HOUSEHOLD_ID, withUnknownUnit()))
				.isInstanceOf(InvalidIngredientException.class);

		verifyNoInteractions(recipePort);
	}

	@Test
	void recipeIsNotEditedToAnUnknownUnit() {
		var recipe = givenRecipeOf(USER_ID);

		assertThatThrownBy(() -> service.updateRecipe(USER_ID, HOUSEHOLD_ID, recipe.id(), withUnknownUnit()))
				.isInstanceOf(InvalidIngredientException.class);

		verify(recipePort, never()).save(any());
	}

	@Test
	void addedRecipeUsesTheStoredSpellingOfItsLabels() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(labelPort.store(HOUSEHOLD_ID, List.of("na gril"))).willReturn(List.of("Na gril"));

		var recipe = service.addRecipe(USER_ID, HOUSEHOLD_ID, labelled("na gril")).recipe();

		assertThat(recipe.details().labels()).containsExactly("Na gril");
		verify(recipePort).save(recipe);
	}

	@Test
	void editedRecipeUsesTheStoredSpellingOfItsLabels() {
		var recipe = givenRecipeOf(USER_ID);
		given(labelPort.store(HOUSEHOLD_ID, List.of("na gril"))).willReturn(List.of("Na gril"));

		var edited = service.updateRecipe(USER_ID, HOUSEHOLD_ID, recipe.id(), labelled("na gril")).recipe();

		assertThat(edited.details().labels()).containsExactly("Na gril");
		verify(recipePort).save(edited);
	}

	@Test
	void memberIsOfferedTheLabelsOfTheHousehold() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(labelPort.findNames(HOUSEHOLD_ID)).willReturn(List.of("Na gril"));

		assertThat(service.listLabels(USER_ID, HOUSEHOLD_ID)).containsExactly("Na gril");
	}

	@Test
	void ratingIsSavedAndTheNewTotalsReturned() {
		var recipeId = UUID.randomUUID();
		var totals = new Rating(2, Optional.of(new BigDecimal("4.5")), Optional.of(4));
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(recipePort.exists(HOUSEHOLD_ID, recipeId)).willReturn(true);
		lenient().when(ratingPort.find(recipeId, USER_ID)).thenReturn(totals);

		var rating = service.rateRecipe(USER_ID, HOUSEHOLD_ID, recipeId, 4);

		assertThat(rating).isEqualTo(totals);
		verify(ratingPort).save(recipeId, USER_ID, 4);
	}

	@Test
	void viewedRecipeCarriesItsRating() {
		var recipe = givenRecipeOf(USER_ID);
		var totals = new Rating(1, Optional.of(new BigDecimal("5")), Optional.of(5));
		lenient().when(ratingPort.find(recipe.id(), USER_ID)).thenReturn(totals);

		assertThat(service.getRecipe(USER_ID, HOUSEHOLD_ID, recipe.id()).rating()).isEqualTo(totals);
	}

	@Test
	void editedRecipeKeepsShowingItsRating() {
		var recipe = givenRecipeOf(USER_ID);
		var totals = new Rating(1, Optional.of(new BigDecimal("5")), Optional.of(5));
		lenient().when(ratingPort.find(recipe.id(), USER_ID)).thenReturn(totals);

		var edited = service.updateRecipe(USER_ID, HOUSEHOLD_ID, recipe.id(), SVICKOVA);

		assertThat(edited.rating()).isEqualTo(totals);
	}

	private static RecipeDetails labelled(String label) {
		return new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(label), SVICKOVA.ingredients(),
				Optional.empty(), Optional.empty());
	}

	private static RecipeDetails withUnknownUnit() {
		var flour = new Ingredient("flour", Optional.of(new BigDecimal("2")), Optional.of("cup"));
		return new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(),
				List.of(flour), Optional.empty(), Optional.empty());
	}

	/** The signed-in user is an ordinary member of the household that has the recipe. */
	private Recipe givenRecipeOf(UUID authorId) {
		var recipe = new Recipe(UUID.randomUUID(), HOUSEHOLD_ID, authorId, "Petra", SVICKOVA, Instant.now());
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(recipePort.findById(HOUSEHOLD_ID, recipe.id())).willReturn(Optional.of(recipe));
		return recipe;
	}

	private static Membership membership(UUID householdId) {
		var member = new Member(UUID.randomUUID(), Optional.of(USER_ID), "Tomáš", MemberType.ADULT, MemberRole.MEMBER,
				Optional.of("tomas@example.com"), MemberAccess.ACCEPTED);
		return new Membership(householdId, "Novákovi", member);
	}

}
