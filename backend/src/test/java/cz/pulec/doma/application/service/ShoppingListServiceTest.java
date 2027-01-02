package cz.pulec.doma.application.service;

import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import cz.pulec.doma.domain.model.ShoppingListSummary;
import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.ItemCheckPort;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.application.ports.out.ShoppingListPort;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberAccess;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.ShoppingListItem;
import cz.pulec.doma.domain.model.UnavailableMealPlanException;
import cz.pulec.doma.domain.model.UnavailableRecipeException;
import java.math.BigDecimal;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.stream.IntStream;
import cz.pulec.doma.domain.model.ShoppingListTooLargeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShoppingListServiceTest {

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID HOUSEHOLD_ID = UUID.randomUUID();

	@Mock
	private HouseholdPort householdPort;
	@Mock
	private ShoppingListPort shoppingListPort;
	@Mock
	private ItemCheckPort itemCheckPort;
	@Mock
	private RecipePort recipePort;
	@Mock
	private MealPlanPort mealPlanPort;

	private ShoppingListService service;

	@BeforeEach
	void setUp() {
		service = new ShoppingListService(householdPort, shoppingListPort, itemCheckPort, recipePort, mealPlanPort,
			new RecipeProperties(List.of("g")));
	}

	@Test
	void typedListIsSavedWithItsAuthor() {
		givenMember();

		var list = service.createShoppingList(USER_ID, HOUSEHOLD_ID, "Nákup",
				List.of(new Ingredient("Sůl", Optional.empty(), Optional.empty())));

		assertThat(list).isNotNull();
		assertThat(list.authorName()).isEqualTo("Lucie");
		assertThat(list.items()).extracting(ShoppingListItem::name).containsExactly("Sůl");
		verify(shoppingListPort).save(list);
	}

	@Test
	void listMissingInTheHouseholdIsNotFound() {
		givenMember();
		var listId = UUID.randomUUID();
		given(shoppingListPort.find(HOUSEHOLD_ID, listId)).willReturn(Optional.empty());

		assertThatThrownBy(() -> service.getShoppingList(USER_ID, HOUSEHOLD_ID, listId))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void listFromRecipesAddsThemUpInTheOrderOfTheRequest() {
		givenMember();
		var gulas = UUID.randomUUID();
		var polevka = UUID.randomUUID();
		given(recipePort.findIngredients(HOUSEHOLD_ID, List.of(gulas, polevka))).willReturn(Map.of(
				polevka, List.of(plain("Mrkev"), plain("Cibule")),
				gulas, List.of(plain("Cibule"), plain("Maso"))));

		var list = service.createFromRecipes(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(gulas, polevka, gulas));

		assertThat(list).isNotNull();
		assertThat(list.items()).extracting(ShoppingListItem::name).containsExactly("Cibule", "Maso", "Mrkev");
		verify(shoppingListPort).save(list);
	}

	@Test
	void listFromPlansCountsRecipesOfBothAndLeavesOutADeletedOne() {
		givenMember();
		var first = UUID.randomUUID();
		var second = UUID.randomUUID();
		var gulas = UUID.randomUUID();
		var deletedMeanwhile = UUID.randomUUID();
		given(mealPlanPort.findRecipeIds(HOUSEHOLD_ID, List.of(first, second))).willReturn(Map.of(
				second, List.of(gulas),
				first, List.of(gulas, deletedMeanwhile)));
		given(recipePort.findIngredients(HOUSEHOLD_ID, List.of(gulas, deletedMeanwhile))).willReturn(Map.of(gulas,
				List.of(new Ingredient("Maso", Optional.of(BigDecimal.ONE), Optional.of("ks")))));

		var list = service.createFromMealPlans(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(first, second, first));

		assertThat(list).isNotNull();
		assertThat(list.items()).singleElement()
				.satisfies(item -> assertThat(item.amount()).contains(BigDecimal.valueOf(2)));
		verify(shoppingListPort).save(list);
	}

	@Test
	void recipeWhichTheHouseholdDoesNotHaveIsRefusedByItsPositionInTheRequest() {
		givenMember();
		var gulas = UUID.randomUUID();
		var unknown = UUID.randomUUID();
		given(recipePort.findIngredients(HOUSEHOLD_ID, List.of(gulas, unknown)))
				.willReturn(Map.of(gulas, List.of(plain("Maso"))));

		assertThatExceptionOfType(UnavailableRecipeException.class)
				.isThrownBy(() -> service.createFromRecipes(USER_ID, HOUSEHOLD_ID, "Nákup",
						List.of(gulas, gulas, unknown)))
				.extracting(UnavailableRecipeException::index)
				.isEqualTo(2);
		verifyNoInteractions(shoppingListPort);
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void planWhichIsUnknownOrHasNoRecipesIsRefusedByItsPositionInTheRequest(boolean knownButEmpty) {
		givenMember();
		var week = UUID.randomUUID();
		var other = UUID.randomUUID();
		var found = new HashMap<UUID, List<UUID>>(Map.of(week, List.of(UUID.randomUUID())));
		if (knownButEmpty) {
			found.put(other, List.of());
		}
		given(mealPlanPort.findRecipeIds(HOUSEHOLD_ID, List.of(week, other))).willReturn(found);

		assertThatExceptionOfType(UnavailableMealPlanException.class)
				.isThrownBy(() -> service.createFromMealPlans(USER_ID, HOUSEHOLD_ID, "Nákup",
						List.of(week, week, other)))
				.extracting(UnavailableMealPlanException::index)
				.isEqualTo(2);
		verifyNoInteractions(shoppingListPort);
	}

	@Test
	void editIsSavedAndTheListOfAnotherHouseholdIsNotFound() {
		givenMember();
		var list = ShoppingList.of(HOUSEHOLD_ID, UUID.randomUUID(), "Petra", "Nákup", List.of(plain("Sůl")),
				Instant.parse("2027-01-02T10:00:00Z"));
		given(shoppingListPort.find(HOUSEHOLD_ID, list.id())).willReturn(Optional.of(list));

		var edited = service.updateShoppingList(USER_ID, HOUSEHOLD_ID, list.id(), 0, "Sobota", List.of());

		assertThat(edited).isNotNull().extracting(ShoppingList::name).isEqualTo("Sobota");
		verify(shoppingListPort).save(edited);
		assertThatExceptionOfType(NotFoundException.class).isThrownBy(
				() -> service.updateShoppingList(USER_ID, HOUSEHOLD_ID, UUID.randomUUID(), 0, "Sobota", List.of()));
	}

	@Test
	void memberDeletesAndListsTheListsOfTheHousehold() {
		givenMember();
		var summary = new ShoppingListSummary(UUID.randomUUID(), "Nákup", "Petra",
				Instant.parse("2027-01-02T10:00:00Z"), Optional.empty());
		given(shoppingListPort.findSummaries(HOUSEHOLD_ID)).willReturn(List.of(summary));
		var listId = UUID.randomUUID();

		given(shoppingListPort.delete(HOUSEHOLD_ID, listId)).willReturn(true);

		service.deleteShoppingList(USER_ID, HOUSEHOLD_ID, listId);

		verify(shoppingListPort).delete(HOUSEHOLD_ID, listId);
		assertThat(service.listShoppingLists(USER_ID, HOUSEHOLD_ID)).containsExactly(summary);
	}

	@Test
	void unchangedListIsNotSaved() {
		givenMember();
		var list = ShoppingList.of(HOUSEHOLD_ID, UUID.randomUUID(), "Petra", "Nákup", List.of(),
				Instant.parse("2027-01-02T10:00:00Z"));
		given(shoppingListPort.find(HOUSEHOLD_ID, list.id())).willReturn(Optional.of(list));

		var edited = service.updateShoppingList(USER_ID, HOUSEHOLD_ID, list.id(), 0, "Nákup", List.of());

		assertThat(edited).isSameAs(list);
		verify(shoppingListPort, never()).save(any());
	}

	private static Ingredient plain(String name) {
		return new Ingredient(name, Optional.empty(), Optional.empty());
	}

	@Test
	void memberChecksAnItemOff() {
		givenMember();
		var listId = UUID.randomUUID();
		var itemId = UUID.randomUUID();
		given(itemCheckPort.setChecked(HOUSEHOLD_ID, listId, itemId, true)).willReturn(true);

		service.checkItem(USER_ID, HOUSEHOLD_ID, listId, itemId, true);

		verify(itemCheckPort).setChecked(HOUSEHOLD_ID, listId, itemId, true);
	}

	@Test
	void itemMissingInTheListIsNotFound() {
		givenMember();

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() ->
				service.checkItem(USER_ID, HOUSEHOLD_ID, UUID.randomUUID(), UUID.randomUUID(), true));
	}

	@Test
	void deletingAListMissingInTheHouseholdIsNotFound() {
		givenMember();

		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.deleteShoppingList(USER_ID, HOUSEHOLD_ID, UUID.randomUUID()));
	}

	@ParameterizedTest
	@CsvSource({"501, 1", "1, 1000000"})
	void listOverTheLimitsIsRefused(int items, int amount) {
		givenMember();
		var recipe = UUID.randomUUID();
		// Different names, so that every ingredient is an item of its own.
		var ingredients = IntStream.range(0, items)
				.mapToObj(index -> new Ingredient("Surovina " + index, Optional.of(BigDecimal.valueOf(amount)),
						Optional.of("ks")))
				.toList();
		given(recipePort.findIngredients(HOUSEHOLD_ID, List.of(recipe))).willReturn(Map.of(recipe, ingredients));

		assertThatExceptionOfType(ShoppingListTooLargeException.class)
				.isThrownBy(() -> service.createFromRecipes(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(recipe)))
				.extracting(ShoppingListTooLargeException::source)
				.isEqualTo(ShoppingListTooLargeException.Source.RECIPES);
		verify(shoppingListPort, never()).save(any());
	}

	@Test
	void listExactlyAtTheLimitsIsSaved() {
		givenMember();
		var recipe = UUID.randomUUID();
		var ingredients = IntStream.range(0, 500)
				.mapToObj(index -> new Ingredient("Surovina " + index, Optional.of(new BigDecimal("999999.99")),
						Optional.of("ks")))
				.toList();
		given(recipePort.findIngredients(HOUSEHOLD_ID, List.of(recipe))).willReturn(Map.of(recipe, ingredients));

		service.createFromRecipes(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(recipe));

		verify(shoppingListPort).save(any());
	}

	private void givenMember() {
		var member = new Member(UUID.randomUUID(), Optional.of(USER_ID), "Lucie", MemberType.ADULT, MemberRole.MEMBER,
				Optional.of("lucie@example.com"), MemberAccess.ACCEPTED);
		given(householdPort.findMembership(USER_ID))
				.willReturn(Optional.of(new Membership(HOUSEHOLD_ID, "Novákovi", member)));
	}

}
