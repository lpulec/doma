package cz.pulec.doma.adapters.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import cz.pulec.doma.domain.model.ShoppingListSummary;
import cz.pulec.doma.domain.model.ShoppingListItemEdit;
import cz.pulec.doma.application.ports.in.CheckItemUseCase;
import cz.pulec.doma.application.ports.in.UpdateShoppingListUseCase;
import cz.pulec.doma.application.ports.in.ListShoppingListsUseCase;
import cz.pulec.doma.application.ports.in.DeleteShoppingListUseCase;
import cz.pulec.doma.adapters.in.web.mapper.ShoppingListWebMapperImpl;
import cz.pulec.doma.application.ports.in.CreateShoppingListUseCase;
import cz.pulec.doma.application.ports.in.GetShoppingListUseCase;
import cz.pulec.doma.domain.model.UnavailableRecipeException;
import cz.pulec.doma.domain.model.UnavailableMealPlanException;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.InvalidItemException;
import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.MealPlanRecipe;
import cz.pulec.doma.domain.model.MealPlanView;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.ParameterizedTest;
import cz.pulec.doma.domain.model.ShoppingListTooLargeException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(ShoppingListController.class)
@Import(ShoppingListWebMapperImpl.class)
@ActiveProfiles("test")
class ShoppingListControllerTest {

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID HOUSEHOLD_ID = UUID.randomUUID();
	private static final UUID LIST_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final String LISTS = "/api/households/" + HOUSEHOLD_ID + "/shopping-lists";

	private static final String LIST_JSON = """
			{"id":"00000000-0000-0000-0000-000000000001","name":"Nákup","authorName":"Lucie",\
			"createdAt":"2027-01-02T10:00:00Z","version":0,"items":[\
			{"id":"00000000-0000-0000-0000-000000000002","name":"Mléko","amount":2,"unit":"l","checked":false}]}""";

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CreateShoppingListUseCase createShoppingList;

	@MockitoBean
	private GetShoppingListUseCase getShoppingList;

	@MockitoBean
	private UpdateShoppingListUseCase updateShoppingList;

	@MockitoBean
	private DeleteShoppingListUseCase deleteShoppingList;

	@MockitoBean
	private ListShoppingListsUseCase listShoppingLists;

	@MockitoBean
	private CheckItemUseCase checkItem;

	@ParameterizedTest
	@CsvSource({"RECIPES, recipeIds", "MEAL_PLANS, mealPlanIds"})
	@DisplayName("The one where the list would be too large and the chosen recipes or plans are reported.")
	void tooLargeListIsReported(ShoppingListTooLargeException.Source source, String field) {
		given(createShoppingList.createFromRecipes(any(), any(), any(), any()))
				.willThrow(new ShoppingListTooLargeException(source));

		var response = mvc.post().uri(LISTS + "/from-recipes").with(signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Nákup\", \"recipeIds\": [\"%s\"]}".formatted(UUID.randomUUID()))
				.exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.errors[0].field").isEqualTo(field);
	}

	@Test
	@DisplayName("The one where an item is checked off.")
	void itemIsCheckedOff() {
		var itemId = UUID.randomUUID();

		var response = mvc.put().uri(LISTS + "/" + LIST_ID + "/items/" + itemId + "/checked")
				.with(signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"checked\": true}").exchange();

		assertThat(response).hasStatus(HttpStatus.NO_CONTENT);
		verify(checkItem).checkItem(USER_ID, HOUSEHOLD_ID, LIST_ID, itemId, true);
	}

	@Test
	@DisplayName("The one where a list of typed items is created and returned, with trimmed names.")
	void createdListIsReturned() {
		var milk = new Ingredient("Mléko", Optional.of(new BigDecimal("2")), Optional.of("l"));
		given(createShoppingList.createShoppingList(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(milk)))
				.willReturn(list());

		var response = create("""
				{"name":" Nákup ","items":[{"name":" Mléko ","amount":2,"unit":"l"}]}""");

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo(LIST_JSON);
	}

	@Test
	@DisplayName("The one where the response says which item is wrong.")
	void wrongItemIsReported() {
		var milk = new Ingredient("Mléko", Optional.empty(), Optional.of("l"));
		willThrow(new InvalidItemException(0, "unit")).given(createShoppingList)
				.createShoppingList(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(milk));

		var response = create("""
				{"name":"Nákup","items":[{"name":"Mléko","unit":"l"}]}""");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().extractingPath("$.errors[0].field").isEqualTo("items[0].unit");
		assertThat(response).bodyJson().extractingPath("$.errors[0].code").isEqualTo("INVALID");
	}

	@Test
	@DisplayName("The one where a member gets a list.")
	void listIsReturned() {
		given(getShoppingList.getShoppingList(USER_ID, HOUSEHOLD_ID, LIST_ID)).willReturn(list());

		var response = mvc.get().uri(LISTS + "/" + LIST_ID).with(signedIn()).exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo(LIST_JSON);
	}

	@Test
	@DisplayName("The one where a list is created from recipes.")
	void listFromRecipesIsReturned() {
		var recipeId = UUID.randomUUID();
		given(createShoppingList.createFromRecipes(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(recipeId)))
				.willReturn(list());

		var response = mvc.post().uri(LISTS + "/from-recipes").with(signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":" Nákup ","recipeIds":["%s"]}""".formatted(recipeId))
				.exchange();

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo(LIST_JSON);
	}

	@Test
	@DisplayName("The one where a list is created from meal plans.")
	void listFromMealPlansIsReturned() {
		var planId = UUID.randomUUID();
		given(createShoppingList.createFromMealPlans(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(planId)))
				.willReturn(list());

		var response = postTo(LISTS + "/from-meal-plans", """
				{"name":" Nákup ","mealPlanIds":["%s"]}""".formatted(planId));

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo(LIST_JSON);
	}

	@Test
	@DisplayName("The one where an unavailable recipe or meal plan is named by its position.")
	void unavailableRecipeOrPlanIsRefused() {
		var id = UUID.randomUUID();
		given(createShoppingList.createFromRecipes(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(id)))
				.willThrow(new UnavailableRecipeException(1));
		given(createShoppingList.createFromMealPlans(USER_ID, HOUSEHOLD_ID, "Nákup", List.of(id)))
				.willThrow(new UnavailableMealPlanException(2));

		var recipes = postTo(LISTS + "/from-recipes", """
				{"name":"Nákup","recipeIds":["%s"]}""".formatted(id));
		var plans = postTo(LISTS + "/from-meal-plans", """
				{"name":"Nákup","mealPlanIds":["%s"]}""".formatted(id));

		assertThat(recipes).hasStatus(HttpStatus.BAD_REQUEST).bodyJson()
				.extractingPath("$.errors[0].field").isEqualTo("recipeIds[1]");
		assertThat(plans).hasStatus(HttpStatus.BAD_REQUEST).bodyJson()
				.extractingPath("$.errors[0].field").isEqualTo("mealPlanIds[2]");
	}

	@Test
	@DisplayName("The one where a list is edited, with trimmed names.")
	void editedListIsReturned() {
		var itemId = UUID.randomUUID();
		var milk = new Ingredient("Mléko", Optional.empty(), Optional.empty());
		var bread = new Ingredient("Chléb", Optional.of(BigDecimal.ONE), Optional.of("ks"));
		given(updateShoppingList.updateShoppingList(USER_ID, HOUSEHOLD_ID, LIST_ID, 0, "Nákup", List.of(
				new ShoppingListItemEdit(Optional.of(itemId), milk),
				new ShoppingListItemEdit(Optional.empty(), bread)))).willReturn(list());

		var response = mvc.put().uri(LISTS + "/" + LIST_ID).with(signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":" Nákup ","version":0,"items":[{"id":"%s","name":" Mléko "},\
						{"name":"Chléb","amount":1,"unit":"ks"}]}""".formatted(itemId))
				.exchange();

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo(LIST_JSON);
	}

	@Test
	@DisplayName("The one where a list is deleted.")
	void listIsDeleted() {
		var response = mvc.delete().uri(LISTS + "/" + LIST_ID).with(signedIn()).with(csrf()).exchange();

		assertThat(response).hasStatus(HttpStatus.NO_CONTENT);
		verify(deleteShoppingList).deleteShoppingList(USER_ID, HOUSEHOLD_ID, LIST_ID);
	}

	@Test
	@DisplayName("The one where the lists are listed without their items.")
	void listsAreListed() {
		given(listShoppingLists.listShoppingLists(USER_ID, HOUSEHOLD_ID)).willReturn(List.of(
				new ShoppingListSummary(LIST_ID, "Nákup", "Lucie", Instant.parse("2027-01-02T10:00:00Z"),
						Optional.empty())));

		var response = mvc.get().uri(LISTS).with(signedIn()).exchange();

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"items":[{"id":"00000000-0000-0000-0000-000000000001","name":"Nákup","authorName":"Lucie",\
				"createdAt":"2027-01-02T10:00:00Z"}]}""");
	}

	private MvcTestResult postTo(String uri, String json) {
		return mvc.post().uri(uri).with(signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json)
				.exchange();
	}

	private MvcTestResult create(String json) {
		return mvc.post().uri(LISTS).with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(json).exchange();
	}

	private static ShoppingList list() {
		var milk = new ShoppingListItem(UUID.fromString("00000000-0000-0000-0000-000000000002"), "Mléko",
				Optional.of(new BigDecimal("2")), Optional.of("l"), false);
		return new ShoppingList(LIST_ID, HOUSEHOLD_ID, USER_ID, "Lucie", "Nákup", List.of(milk),
				Instant.parse("2027-01-02T10:00:00Z"), 0, Optional.empty());
	}

	private static RequestPostProcessor signedIn() {
		return authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()));
	}

}
