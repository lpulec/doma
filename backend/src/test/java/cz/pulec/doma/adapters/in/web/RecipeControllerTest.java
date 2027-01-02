package cz.pulec.doma.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import cz.pulec.doma.adapters.in.web.mapper.RecipeWebMapperImpl;
import cz.pulec.doma.application.ports.in.AddRecipeUseCase;
import cz.pulec.doma.application.ports.in.DeleteRecipeUseCase;
import cz.pulec.doma.application.ports.in.GetRecipeUseCase;
import cz.pulec.doma.application.ports.in.ListLabelsUseCase;
import cz.pulec.doma.application.ports.in.ListRecipesUseCase;
import cz.pulec.doma.application.ports.in.ListUnitsUseCase;
import cz.pulec.doma.application.ports.in.RateRecipeUseCase;
import cz.pulec.doma.application.ports.in.UpdateRecipeUseCase;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.InvalidIngredientException;
import cz.pulec.doma.domain.model.Rating;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeOrder;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(RecipeController.class)
@Import(RecipeWebMapperImpl.class)
class RecipeControllerTest {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private AddRecipeUseCase addRecipe;

	@MockitoBean
	private GetRecipeUseCase getRecipe;

	@MockitoBean
	private ListRecipesUseCase listRecipes;

	@MockitoBean
	private RateRecipeUseCase rateRecipe;

	@MockitoBean
	private UpdateRecipeUseCase updateRecipe;

	@MockitoBean
	private DeleteRecipeUseCase deleteRecipe;

	@MockitoBean
	private ListLabelsUseCase listLabels;

	@MockitoBean
	private ListUnitsUseCase listUnits;

	@Test
	@DisplayName("The one where a member rates a recipe and gets the new average back.")
	void ratingReturnsTheNewTotals() {
		var userId = UUID.randomUUID();
		var householdId = UUID.randomUUID();
		var recipeId = UUID.randomUUID();
		given(rateRecipe.rateRecipe(userId, householdId, recipeId, 4))
				.willReturn(new Rating(2, Optional.of(new BigDecimal("4.5")), Optional.of(4)));

		var response = mvc.put().uri("/api/households/" + householdId + "/recipes/" + recipeId + "/rating")
				.with(authentication(new UsernamePasswordAuthenticationToken(userId, null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"stars":4}""")
				.exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"count":2,"average":4.5,"own":4}""");
	}

	@ParameterizedTest(name = "{0}")
	@CsvSource(value = {
			"?sort=NAME&direction=ASC, NAME, true",
			"?sort=RATING, RATING, false",
			"?direction=ASC, CREATED, true",
			"'', CREATED, false"})
	@DisplayName("The one where the list is asked for in the chosen order, newest first unless said otherwise.")
	void listTakesTheOrderFromTheRequest(String query, RecipeOrder.Key key, boolean ascending) {
		var userId = UUID.randomUUID();
		var householdId = UUID.randomUUID();

		mvc.get().uri("/api/households/" + householdId + "/recipes" + query)
				.with(authentication(new UsernamePasswordAuthenticationToken(userId, null, List.of())))
				.exchange();

		verify(listRecipes).listRecipes(eq(userId), eq(householdId), anyInt(), anyInt(),
				eq(new RecipeOrder(key, ascending)));
	}

	@ParameterizedTest(name = "size={0}")
	@ValueSource(ints = {0, 13, 1000})
	@DisplayName("The one where a page size other than 12, 24 or 48 is refused.")
	void otherPageSizeIsRefused(int size) {
		var response = mvc.get().uri("/api/households/" + UUID.randomUUID() + "/recipes?size=" + size)
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
		assertThat(response).bodyJson().extractingPath("$.errors[0].field").isEqualTo("size");
		assertThat(response).bodyJson().extractingPath("$.errors[0].code").isEqualTo("INVALID");
		verifyNoInteractions(listRecipes);
	}

	@Test
	@DisplayName("The one where someone else changed the recipe at the same moment and the later change gets 409.")
	void simultaneousChangeIsConflict() {
		given(updateRecipe.updateRecipe(any(), any(), any(), any()))
				.willThrow(new ConcurrentChangeException(new RuntimeException()));

		var response = mvc.put().uri("/api/households/" + UUID.randomUUID() + "/recipes/" + UUID.randomUUID())
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Guláš","portions":4,"difficulty":"HIGH","labels":[],"ingredients":[{"name":"flour"}]}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.CONFLICT);
		assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("CONCURRENT_CHANGE");
	}

	@Test
	@DisplayName("The one where the units of ingredients are offered in their order.")
	void unitsAreOffered() {
		given(listUnits.listUnits()).willReturn(List.of("g", "lžička"));

		var response = mvc.get().uri("/api/ingredient-units")
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"units":["g","lžička"]}""");
	}

	@Test
	@DisplayName("The one where the labels of the household are offered.")
	void labelsAreOffered() {
		var userId = UUID.randomUUID();
		var householdId = UUID.randomUUID();
		given(listLabels.listLabels(userId, householdId)).willReturn(List.of("Na gril"));

		var response = mvc.get().uri("/api/households/" + householdId + "/recipe-labels")
				.with(authentication(new UsernamePasswordAuthenticationToken(userId, null, List.of())))
				.exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"labels":["Na gril"]}""");
	}

	@Test
	@DisplayName("The one where texts are typed with spaces around them and are saved without them.")
	void textsAreTrimmed() {
		var response = mvc.post().uri("/api/households/" + UUID.randomUUID() + "/recipes")
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":" Svíčková ","portions":4,"difficulty":"HIGH","labels":[" Na gril "],\
						"ingredients":[{"name":" flour "}],"instructions":" Cook. ","notes":"   "}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.CREATED);
		var details = ArgumentCaptor.forClass(RecipeDetails.class);
		verify(addRecipe).addRecipe(any(), any(), details.capture());
		assertThat(details.getValue()).isEqualTo(new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of("Na gril"),
				List.of(new Ingredient("flour", Optional.empty(), Optional.empty())), Optional.of("Cook."),
				Optional.empty()));
	}

	@Test
	@DisplayName("The one where a name, a label and an ingredient name are only spaces and are refused.")
	void textsOfOnlySpacesAreRefused() {
		var response = mvc.post().uri("/api/households/" + UUID.randomUUID() + "/recipes")
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"  ","portions":4,"difficulty":"HIGH","labels":["  "],\
						"ingredients":[{"name":"  "}]}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"name","code":"REQUIRED"},\
				{"field":"labels[0]","code":"REQUIRED"},{"field":"ingredients[0].name","code":"REQUIRED"}]}""");
		verifyNoInteractions(addRecipe);
	}

	@Test
	@DisplayName("The one where a recipe has no ingredient and the ingredients are reported as required.")
	void emptyIngredientsAreRequired() {
		var response = mvc.post().uri("/api/households/" + UUID.randomUUID() + "/recipes")
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Svíčková","portions":4,"difficulty":"HIGH","labels":[],"ingredients":[]}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"ingredients","code":"REQUIRED"}]}""");
	}

	@Test
	@DisplayName("The one where the second ingredient is refused and the error names its field.")
	void invalidIngredientIsReportedByItsField() {
		given(addRecipe.addRecipe(any(), any(), any())).willThrow(new InvalidIngredientException(1, "unit"));

		var response = mvc.post().uri("/api/households/" + UUID.randomUUID() + "/recipes")
				.with(authentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Svíčková","portions":4,"difficulty":"HIGH","labels":[],\
						"ingredients":[{"name":"flour"},{"name":"salt","unit":"g"}]}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"ingredients[1].unit","code":"INVALID"}]}""");
	}

}
