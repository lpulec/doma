package cz.pulec.doma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@DisplayName("Recipes")
class RecipeAcceptanceIT {

	private static final FakeGoogle GOOGLE = new FakeGoogle();
	private static final String AUTH_COOKIE = "DOMA_AUTH";
	private static final String SVICKOVA = """
			{"name":"Svíčková","portions":4,"difficulty":"HIGH","labels":[],\
			"ingredients":[{"name":"flour","amount":500,"unit":"g"}]}""";

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void googleProperties(DynamicPropertyRegistry registry) {
		registry.add("DOMA_GOOGLE_CLIENT_ID", () -> FakeGoogle.CLIENT_ID);
		registry.add("DOMA_GOOGLE_CLIENT_SECRET", () -> "doma-test-secret");
		var provider = "spring.security.oauth2.client.provider.google.";
		registry.add(provider + "authorization-uri", () -> GOOGLE.url("/authorize"));
		registry.add(provider + "token-uri", () -> GOOGLE.url("/token"));
		registry.add(provider + "jwk-set-uri", () -> GOOGLE.url("/jwks"));
		registry.add(provider + "user-info-uri", () -> GOOGLE.url("/userinfo"));
	}

	@Nested
	@DisplayName("Must let every member with access to the household add, view and rate its recipes")
	class MustLetEveryMemberWithAccessAddViewAndRate {

		@Test
		@DisplayName("The one where Tomáš, a member, adds „Svíčková“ and Petra sees it with Tomáš as the one who "
				+ "added it.")
		void recipeOfMemberIsSeenWithAuthor() throws Exception {
			var petra = signIn("google-petra-recipe-adds", "petra-recipe-adds@example.com");
			var householdId = createNovakovi(petra);
			invite(petra, householdId, "Tomáš", "tomas-recipe-adds@example.com");
			var tomas = signIn("google-tomas-recipe-adds", "tomas-recipe-adds@example.com");
			acceptInvitation(tomas);

			var recipeId = createdId(postJson(tomas, recipesPath(householdId), SVICKOVA));

			mockMvc.perform(get(recipesPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalItems").value(1))
					.andExpect(jsonPath("$.items[0].id").value(recipeId))
					.andExpect(jsonPath("$.items[0].name").value("Svíčková"));
			mockMvc.perform(get(recipePath(householdId, recipeId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Svíčková"))
					.andExpect(jsonPath("$.authorName").value("Tomáš"));
		}

		@Test
		@DisplayName("The one where Jana has not accepted her invitation yet and the system behaves as if the "
				+ "recipes did not exist.")
		void invitedMemberSeesNoRecipes() throws Exception {
			var petra = signIn("google-petra-recipe-invites", "petra-recipe-invites@example.com");
			var householdId = createNovakovi(petra);
			var recipeId = createdId(postJson(petra, recipesPath(householdId), SVICKOVA));
			invite(petra, householdId, "Jana", "jana-recipe-invites@example.com");
			var jana = signIn("google-jana-recipe-invites", "jana-recipe-invites@example.com");

			expectNotFound(mockMvc.perform(get(recipesPath(householdId)).cookie(jana)));
			expectNotFound(mockMvc.perform(get(recipePath(householdId, recipeId)).cookie(jana)));
			expectNotFound(postJson(jana, recipesPath(householdId), SVICKOVA));
			expectNotFound(sendJson(put(recipePath(householdId, recipeId) + "/rating"), jana, """
					{"stars":5}"""));

			// Nothing Jana tried has been saved.
			mockMvc.perform(get(recipesPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalItems").value(1))
					.andExpect(jsonPath("$.items[0].rating.count").value(0));
		}

	}

	@Nested
	@DisplayName("Must keep recipes invisible to other households")
	class MustKeepRecipesInvisibleToOtherHouseholds {

		@Test
		@DisplayName("The one where Karel from the Dvořákovi household knows the ID of a Novákovi recipe and gets "
				+ "the same answer as for one that does not exist, whether he views, rates, edits or deletes it.")
		void recipeOfOtherHouseholdLooksNonexistent() throws Exception {
			var petra = signIn("google-petra-recipe-hides", "petra-recipe-hides@example.com");
			var novakovi = createNovakovi(petra);
			var recipeId = createdId(postJson(petra, recipesPath(novakovi), SVICKOVA));
			var karel = signIn("google-karel-recipe-hides", "karel-recipe-hides@example.com");
			var dvorakovi = createHousehold(karel, "Dvořákovi", "Karel");
			var nonexistentId = UUID.randomUUID().toString();

			// Karel may try the ID in his own household as well as in the household it belongs to.
			for (var householdId : List.of(dvorakovi, novakovi)) {
				for (var id : List.of(nonexistentId, recipeId)) {
					var path = recipePath(householdId, id);
					expectNotFound(mockMvc.perform(get(path).cookie(karel)));
					expectNotFound(sendJson(put(path + "/rating"), karel, """
							{"stars":5}"""));
					expectNotFound(sendJson(put(path), karel, SVICKOVA.replace("Svíčková", "Guláš")));
					expectNotFound(sendJson(delete(path), karel, ""));
				}
			}

			// Nothing Karel tried has changed the recipe.
			mockMvc.perform(get(recipePath(novakovi, recipeId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Svíčková"))
					.andExpect(jsonPath("$.rating.count").value(0));
		}

	}

	@Nested
	@DisplayName("Must let only the member who added a recipe and administrators edit or delete it")
	class MustLetOnlyAuthorAndAdministratorsEditOrDelete {

		@Test
		@DisplayName("Who tries to change Tomáš's recipe: Tomáš. Result: allowed.")
		void authorMayEditAndDelete() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("author");

			expectAllowed(kitchen, kitchen.tomas());
		}

		@Test
		@DisplayName("Who tries to change Tomáš's recipe: Petra, an administrator. Result: allowed.")
		void administratorMayEditAndDelete() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("administrator");

			expectAllowed(kitchen, kitchen.petra());
		}

		@Test
		@DisplayName("Who tries to change Tomáš's recipe: Jana, another member. Result: refused.")
		void otherMemberIsRefused() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("other");
			invite(kitchen.petra(), kitchen.householdId(), "Jana", "jana-recipe-other@example.com");
			var jana = signIn("google-jana-recipe-other", "jana-recipe-other@example.com");
			acceptInvitation(jana);

			expectForbidden(editRecipe(kitchen, jana));
			expectForbidden(deleteRecipe(kitchen, jana));

			expectUnchanged(kitchen);
		}

		@Test
		@DisplayName("Who tries to change Tomáš's recipe: Tomáš after he was removed. Result: behaves as if the "
				+ "recipe did not exist.")
		void removedAuthorSeesNoRecipe() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("removed");
			removeMember(kitchen.petra(), kitchen.householdId(), kitchen.tomasMemberId());

			expectNotFound(editRecipe(kitchen, kitchen.tomas()));
			expectNotFound(deleteRecipe(kitchen, kitchen.tomas()));

			expectUnchanged(kitchen);
		}

		@Test
		@DisplayName("Who tries to change Tomáš's recipe: Tomáš after he got access again. Result: allowed.")
		void returningAuthorMayEditAndDelete() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("returning");
			removeMember(kitchen.petra(), kitchen.householdId(), kitchen.tomasMemberId());
			invite(kitchen.petra(), kitchen.householdId(), "Tomáš", "tomas-recipe-returning@example.com");
			acceptInvitation(kitchen.tomas());

			expectAllowed(kitchen, kitchen.tomas());
		}

		private ResultActions editRecipe(Kitchen kitchen, Cookie who) throws Exception {
			return sendJson(put(recipePath(kitchen.householdId(), kitchen.recipeId())), who,
					SVICKOVA.replace("Svíčková", "Guláš"));
		}

		private ResultActions deleteRecipe(Kitchen kitchen, Cookie who) throws Exception {
			return sendJson(delete(recipePath(kitchen.householdId(), kitchen.recipeId())), who, "");
		}

		private void expectAllowed(Kitchen kitchen, Cookie who) throws Exception {
			editRecipe(kitchen, who)
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Guláš"));
			deleteRecipe(kitchen, who).andExpect(status().isNoContent());
			expectNotFound(mockMvc.perform(
					get(recipePath(kitchen.householdId(), kitchen.recipeId())).cookie(kitchen.petra())));
		}

		private void expectForbidden(ResultActions response) throws Exception {
			response.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
		}

		private void expectUnchanged(Kitchen kitchen) throws Exception {
			mockMvc.perform(get(recipePath(kitchen.householdId(), kitchen.recipeId())).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Svíčková"));
		}

	}

	@Nested
	@DisplayName("Must keep the recipes of a member who loses access, with their name")
	class MustKeepRecipesOfMemberWhoLosesAccess {

		@Test
		@DisplayName("The one where Petra removes Tomáš and „Svíčková“ still shows that he added it.")
		void recipeOfRemovedMemberKeepsTheirName() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("kept");

			removeMember(kitchen.petra(), kitchen.householdId(), kitchen.tomasMemberId());

			mockMvc.perform(get(recipePath(kitchen.householdId(), kitchen.recipeId())).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Svíčková"))
					.andExpect(jsonPath("$.authorName").value("Tomáš"));
		}

		@Test
		@DisplayName("The one where Petra edits the recipe and it still shows Tomáš, not her.")
		void editByAnotherMemberKeepsTheNameOfWhoAddedIt() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("edited");
			removeMember(kitchen.petra(), kitchen.householdId(), kitchen.tomasMemberId());
			var path = recipePath(kitchen.householdId(), kitchen.recipeId());

			sendJson(put(path), kitchen.petra(), SVICKOVA.replace("Svíčková", "Guláš"))
					.andExpect(status().isOk());

			mockMvc.perform(get(path).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Guláš"))
					.andExpect(jsonPath("$.authorName").value("Tomáš"));
		}

	}

	@Nested
	@DisplayName("Should show the current name of the member who added a recipe")
	class ShouldShowCurrentNameOfAuthor {

		@Test
		@DisplayName("The one where Petra renames „Tomáš“ to „Tomáš Novák“ and his recipes show the new name.")
		void recipesShowTheNewNameOfRenamedMember() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("renamed");
			var householdId = kitchen.householdId();
			var secondRecipeId = createdId(postJson(kitchen.tomas(), recipesPath(householdId),
					SVICKOVA.replace("Svíčková", "Guláš")));

			// The e-mail stays, so Tomáš keeps their access.
			sendJson(put("/api/households/" + householdId + "/members/" + kitchen.tomasMemberId()), kitchen.petra(),
					"""
					{"name":"Tomáš Novák","type":"ADULT","role":"MEMBER",\
					"email":"tomas-recipe-renamed@example.com"}""")
					.andExpect(status().isOk());

			for (var recipeId : List.of(kitchen.recipeId(), secondRecipeId)) {
				mockMvc.perform(get(recipePath(householdId, recipeId)).cookie(kitchen.petra()))
						.andExpect(status().isOk())
						.andExpect(jsonPath("$.authorName").value("Tomáš Novák"));
			}
		}

	}

	@Nested
	@DisplayName("Must refuse a recipe with a missing or invalid required detail")
	class MustRefuseRecipeWithMissingOrInvalidRequiredDetail {

		private static final String INGREDIENTS = """
				"ingredients":[{"name":"flour","amount":500,"unit":"g"}]""";

		@Test
		@DisplayName("The one where „Svíčková“ has 4 portions, high difficulty and one ingredient and is saved.")
		void completeRecipeIsSaved() throws Exception {
			var petra = signIn("google-petra-recipe-complete", "petra-recipe-complete@example.com");
			var householdId = createNovakovi(petra);

			postJson(petra, recipesPath(householdId), SVICKOVA).andExpect(status().isCreated());

			expectRecipeCount(petra, householdId, 1);
		}

		@Test
		@DisplayName("The one where the name is missing and the recipe is refused.")
		void recipeWithoutNameIsRefused() throws Exception {
			expectRefused("no-name", """
					{"portions":4,"difficulty":"HIGH","labels":[],%s}""".formatted(INGREDIENTS),
					"name", "REQUIRED");
		}

		@Test
		@DisplayName("The one where the recipe has 0 portions and is refused.")
		void recipeWithZeroPortionsIsRefused() throws Exception {
			expectRefused("no-portions", """
					{"name":"Svíčková","portions":0,"difficulty":"HIGH","labels":[],%s}""".formatted(INGREDIENTS),
					"portions", "INVALID");
		}

		@Test
		@DisplayName("The one where the difficulty is missing and the recipe is refused.")
		void recipeWithoutDifficultyIsRefused() throws Exception {
			expectRefused("no-difficulty", """
					{"name":"Svíčková","portions":4,"labels":[],%s}""".formatted(INGREDIENTS),
					"difficulty", "REQUIRED");
		}

		@Test
		@DisplayName("The one where the recipe has no ingredient and is refused.")
		void recipeWithoutIngredientsIsRefused() throws Exception {
			expectRefused("no-ingredients", """
					{"name":"Svíčková","portions":4,"difficulty":"HIGH","labels":[],"ingredients":[]}""",
					"ingredients", "REQUIRED");
		}

		private void expectRefused(String suffix, String recipe, String field, String code) throws Exception {
			var petra = signIn("google-petra-recipe-" + suffix, "petra-recipe-%s@example.com".formatted(suffix));
			var householdId = createNovakovi(petra);

			postJson(petra, recipesPath(householdId), recipe)
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.errors.length()").value(1))
					.andExpect(jsonPath("$.errors[0].field").value(field))
					.andExpect(jsonPath("$.errors[0].code").value(code));

			expectRecipeCount(petra, householdId, 0);
		}

		private void expectRecipeCount(Cookie petra, String householdId, int count) throws Exception {
			mockMvc.perform(get(recipesPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalItems").value(count));
		}

	}

	@Nested
	@DisplayName("Must accept an ingredient only with a valid combination of amount and unit")
	class MustAcceptIngredientOnlyWithValidAmountAndUnit {

		@Test
		@DisplayName("The one where flour has the amount 500 and the unit g and is saved.")
		void amountWithUnitIsSaved() throws Exception {
			var ingredient = savedIngredient("flour", """
					{"name":"flour","amount":500,"unit":"g"}""");

			ingredient.andExpect(jsonPath("$.ingredients[0].name").value("flour"))
					.andExpect(jsonPath("$.ingredients[0].amount").value(500.0))
					.andExpect(jsonPath("$.ingredients[0].unit").value("g"));
		}

		@Test
		@DisplayName("The one where eggs have the amount 3 and no unit and are saved.")
		void amountWithoutUnitIsSaved() throws Exception {
			var ingredient = savedIngredient("eggs", """
					{"name":"eggs","amount":3}""");

			ingredient.andExpect(jsonPath("$.ingredients[0].name").value("eggs"))
					.andExpect(jsonPath("$.ingredients[0].amount").value(3.0))
					.andExpect(jsonPath("$.ingredients[0].unit").doesNotExist());
		}

		@Test
		@DisplayName("The one where salt has neither an amount nor a unit and is saved.")
		void ingredientWithoutAmountAndUnitIsSaved() throws Exception {
			var ingredient = savedIngredient("salt", """
					{"name":"salt"}""");

			ingredient.andExpect(jsonPath("$.ingredients[0].name").value("salt"))
					.andExpect(jsonPath("$.ingredients[0].amount").doesNotExist())
					.andExpect(jsonPath("$.ingredients[0].unit").doesNotExist());
		}

		@Test
		@DisplayName("The one where salt has the unit g and no amount and is refused.")
		void unitWithoutAmountIsRefused() throws Exception {
			expectIngredientRefused("unit-only", """
					{"name":"salt","unit":"g"}""", "ingredients[0].unit");
		}

		@Test
		@DisplayName("The one where flour has the amount 0 and the unit g and is refused.")
		void zeroAmountIsRefused() throws Exception {
			expectIngredientRefused("zero-amount", """
					{"name":"flour","amount":0,"unit":"g"}""", "ingredients[0].amount");
		}

		@Test
		@DisplayName("The one where flour has the amount 2 and a unit which is not on the list and is refused.")
		void unknownUnitIsRefused() throws Exception {
			expectIngredientRefused("unknown-unit", """
					{"name":"flour","amount":2,"unit":"cup"}""", "ingredients[0].unit");
		}

		/** Adds a recipe with the one ingredient and reads it back. */
		private ResultActions savedIngredient(String suffix, String ingredient) throws Exception {
			var petra = signIn("google-petra-ingredient-" + suffix,
					"petra-ingredient-%s@example.com".formatted(suffix));
			var householdId = createNovakovi(petra);

			var recipeId = createdId(postJson(petra, recipesPath(householdId), recipeWith(ingredient)));

			return mockMvc.perform(get(recipePath(householdId, recipeId)).cookie(petra))
					.andExpect(status().isOk());
		}

		private void expectIngredientRefused(String suffix, String ingredient, String field) throws Exception {
			var petra = signIn("google-petra-ingredient-" + suffix,
					"petra-ingredient-%s@example.com".formatted(suffix));
			var householdId = createNovakovi(petra);

			postJson(petra, recipesPath(householdId), recipeWith(ingredient))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.errors.length()").value(1))
					.andExpect(jsonPath("$.errors[0].field").value(field))
					.andExpect(jsonPath("$.errors[0].code").value("INVALID"));

			mockMvc.perform(get(recipesPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalItems").value(0));
		}

		private String recipeWith(String ingredient) {
			return """
					{"name":"Svíčková","portions":4,"difficulty":"HIGH","labels":[],"ingredients":[%s]}"""
					.formatted(ingredient);
		}

	}

	@Nested
	@DisplayName("Should store a new label and offer it to the whole household")
	class ShouldStoreNewLabelAndOfferItToHousehold {

		private static final String GRILLED = SVICKOVA.replace("\"labels\":[]", "\"labels\":[\"Na gril\"]");

		@Test
		@DisplayName("The one where Tomáš labels a recipe „Na gril“ and Petra is then offered it.")
		void newLabelIsOfferedToOtherMember() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("label-offered");
			var householdId = kitchen.householdId();

			var recipeId = createdId(postJson(kitchen.tomas(), recipesPath(householdId), GRILLED));

			expectOfferedLabels(kitchen.petra(), householdId, "Na gril");
			expectRecipeLabels(kitchen.petra(), householdId, recipeId, "Na gril");
		}

		@Test
		@DisplayName("The one where Petra types „na gril“ and the stored „Na gril“ is used.")
		void storedSpellingIsUsed() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("label-spelling");
			var householdId = kitchen.householdId();
			createdId(postJson(kitchen.tomas(), recipesPath(householdId), GRILLED));

			var recipeId = createdId(postJson(kitchen.petra(), recipesPath(householdId),
					GRILLED.replace("Na gril", "na gril")));

			expectRecipeLabels(kitchen.petra(), householdId, recipeId, "Na gril");
			expectOfferedLabels(kitchen.petra(), householdId, "Na gril");
		}

		@Test
		@DisplayName("The one where the household has no labels yet and nothing is offered.")
		void householdWithoutLabelsIsOfferedNothing() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("label-none");

			expectOfferedLabels(kitchen.petra(), kitchen.householdId());
		}

		@Test
		@DisplayName("The one where the Dvořákovi household is not offered „Na gril“.")
		void otherHouseholdIsNotOfferedTheLabel() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("label-foreign");
			createdId(postJson(kitchen.tomas(), recipesPath(kitchen.householdId()), GRILLED));
			var karel = signIn("google-karel-recipe-label", "karel-recipe-label@example.com");
			var dvorakovi = createHousehold(karel, "Dvořákovi", "Karel");

			expectOfferedLabels(karel, dvorakovi);
		}

		private void expectOfferedLabels(Cookie signIn, String householdId, String... labels) throws Exception {
			mockMvc.perform(get("/api/households/" + householdId + "/recipe-labels").cookie(signIn))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.labels", equalTo(List.of(labels))));
		}

		private void expectRecipeLabels(Cookie signIn, String householdId, String recipeId, String... labels)
				throws Exception {
			mockMvc.perform(get(recipePath(householdId, recipeId)).cookie(signIn))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.labels", equalTo(List.of(labels))));
		}

	}

	/** The Novákovi household where Tomáš has added a recipe. */
	@Nested
	@DisplayName("Must count one rating of 1 to 5 whole stars per member")
	class MustCountOneRatingPerMember {

		@Test
		@DisplayName("The one where Tomáš gives 5 and Petra 4, and the average is 4.5 from 2 ratings.")
		void ratingsOfTwoMembersAreAveraged() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("rating-average");

			rate(kitchen, kitchen.tomas(), 5).andExpect(status().isOk());
			rate(kitchen, kitchen.petra(), 4).andExpect(status().isOk());

			expectRating(kitchen, 4.5, 2);
		}

		@Test
		@DisplayName("The one where Tomáš changes his 5 to 3, and the average is 3.5, still from 2 ratings.")
		void changedRatingReplacesThePreviousOne() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("rating-change");
			rate(kitchen, kitchen.tomas(), 5).andExpect(status().isOk());
			rate(kitchen, kitchen.petra(), 4).andExpect(status().isOk());

			rate(kitchen, kitchen.tomas(), 3).andExpect(status().isOk());

			expectRating(kitchen, 3.5, 2);
		}

		@Test
		@DisplayName("The one where Tomáš is removed and his rating still counts.")
		void ratingOfRemovedMemberStillCounts() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("rating-removed");
			rate(kitchen, kitchen.tomas(), 5).andExpect(status().isOk());
			rate(kitchen, kitchen.petra(), 4).andExpect(status().isOk());

			removeMember(kitchen.petra(), kitchen.householdId(), kitchen.tomasMemberId());

			expectRating(kitchen, 4.5, 2);
		}

		@Test
		@DisplayName("The one where nobody has rated the recipe and it is unrated, not 0.")
		void recipeNobodyRatedIsUnrated() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("rating-none");

			expectUnrated(kitchen);
		}

		@Test
		@DisplayName("The one where a rating of 0 or 6 is refused.")
		void ratingOutsideOneToFiveIsRefused() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("rating-range");

			rate(kitchen, kitchen.tomas(), 0).andExpect(status().isBadRequest());
			rate(kitchen, kitchen.tomas(), 6).andExpect(status().isBadRequest());

			expectUnrated(kitchen);
		}

		private ResultActions rate(Kitchen kitchen, Cookie who, int stars) throws Exception {
			var path = recipePath(kitchen.householdId(), kitchen.recipeId()) + "/rating";
			return sendJson(put(path), who, "{\"stars\":%d}".formatted(stars));
		}

		private void expectRating(Kitchen kitchen, double average, int count) throws Exception {
			mockMvc.perform(get(recipePath(kitchen.householdId(), kitchen.recipeId())).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.rating.average").value(average))
					.andExpect(jsonPath("$.rating.count").value(count));
		}

		private void expectUnrated(Kitchen kitchen) throws Exception {
			mockMvc.perform(get(recipePath(kitchen.householdId(), kitchen.recipeId())).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.rating.average").doesNotExist())
					.andExpect(jsonPath("$.rating.count").value(0));
		}

	}

	@Nested
	@DisplayName("Should sort recipes by name, date of creation or rating in both directions")
	class ShouldSortRecipes {

		@Test
		@DisplayName("The one where „Čočka“ comes after „Cuketa“ and before „Dort“ when sorted by name.")
		void namesAreSortedInCzechOrder() throws Exception {
			var petra = signIn("google-petra-recipe-sort-name", "petra-recipe-sort-name@example.com");
			var householdId = createNovakovi(petra);
			add(petra, householdId, "Cuketa");
			add(petra, householdId, "Čočka");
			add(petra, householdId, "Dort");

			expectOrder(petra, householdId, "sort=NAME&direction=ASC", "Cuketa", "Čočka", "Dort");
		}

		@Test
		@DisplayName("The one where an unrated recipe is last, whether the best or the worst rated come first.")
		void unratedRecipeIsLastInBothDirections() throws Exception {
			var petra = signIn("google-petra-recipe-sort-rating", "petra-recipe-sort-rating@example.com");
			var householdId = createNovakovi(petra);
			rate(petra, householdId, add(petra, householdId, "Guláš"), 5);
			rate(petra, householdId, add(petra, householdId, "Dort"), 2);
			add(petra, householdId, "Čočka");

			expectOrder(petra, householdId, "sort=RATING&direction=DESC", "Guláš", "Dort", "Čočka");
			expectOrder(petra, householdId, "sort=RATING&direction=ASC", "Dort", "Guláš", "Čočka");
		}

		private String add(Cookie who, String householdId, String name) throws Exception {
			return createdId(postJson(who, recipesPath(householdId), SVICKOVA.replace("Svíčková", name)));
		}

		private void rate(Cookie who, String householdId, String recipeId, int stars) throws Exception {
			var path = recipePath(householdId, recipeId) + "/rating";
			sendJson(put(path), who, "{\"stars\":%d}".formatted(stars)).andExpect(status().isOk());
		}

		private void expectOrder(Cookie who, String householdId, String query, String... names) throws Exception {
			mockMvc.perform(get(recipesPath(householdId) + "?" + query).cookie(who))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items[*].name", equalTo(List.of(names))));
		}

	}

	@Nested
	@DisplayName("Must show every recipe exactly once across the pages")
	class MustShowEveryRecipeExactlyOnce {

		@Test
		@DisplayName("The one where 30 recipes at 12 per page give pages of 12, 12 and 6, "
				+ "even when several have the same rating.")
		void pagesHaveEveryRecipeOnce() throws Exception {
			var petra = signIn("google-petra-recipe-pages", "petra-recipe-pages@example.com");
			var householdId = createNovakovi(petra);
			var added = new ArrayList<String>();
			for (var number = 1; number <= 30; number++) {
				var recipeId = createdId(postJson(petra, recipesPath(householdId),
						SVICKOVA.replace("Svíčková", "Recept " + number)));
				added.add(recipeId);
				// Only two different ratings and some recipes unrated, so that many are equal.
				if (number % 3 != 0) {
					sendJson(put(recipePath(householdId, recipeId) + "/rating"), petra,
							"{\"stars\":%d}".formatted(3 + number % 2)).andExpect(status().isOk());
				}
			}

			var shown = new ArrayList<String>();
			var sizes = new ArrayList<Integer>();
			for (var page = 0; page < 3; page++) {
				var content = mockMvc.perform(get(recipesPath(householdId) + "?sort=RATING&size=12&page=" + page)
								.cookie(petra))
						.andExpect(status().isOk())
						.andExpect(jsonPath("$.totalItems").value(30))
						.andReturn().getResponse().getContentAsString();
				List<String> ids = JsonPath.read(content, "$.items[*].id");
				sizes.add(ids.size());
				shown.addAll(ids);
			}

			assertThat(sizes).containsExactly(12, 12, 6);
			assertThat(shown).containsExactlyInAnyOrderElementsOf(added);
		}

		@Test
		@DisplayName("The one where a page size other than 12, 24 or 48 is refused.")
		void otherPageSizeIsRefused() throws Exception {
			var petra = signIn("google-petra-recipe-page-size", "petra-recipe-page-size@example.com");
			var householdId = createNovakovi(petra);

			mockMvc.perform(get(recipesPath(householdId) + "?size=13").cookie(petra))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		}

	}

	@Nested
	@DisplayName("Must delete a recipe permanently, including its ratings")
	class MustDeleteRecipePermanently {

		@Test
		@DisplayName("The one where Tomáš deletes „Svíčková“ and nobody in the household can open it any more.")
		void deletedRecipeCannotBeOpenedByAnyone() throws Exception {
			var kitchen = novakoviWithRecipeOfTomas("permanent-delete");
			var path = recipePath(kitchen.householdId(), kitchen.recipeId());
			sendJson(put(path + "/rating"), kitchen.petra(), "{\"stars\":5}").andExpect(status().isOk());

			sendJson(delete(path), kitchen.tomas(), "").andExpect(status().isNoContent());

			expectNotFound(mockMvc.perform(get(path).cookie(kitchen.tomas())));
			expectNotFound(mockMvc.perform(get(path).cookie(kitchen.petra())));
			mockMvc.perform(get(recipesPath(kitchen.householdId())).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalItems").value(0));
		}

	}

	private record Kitchen(Cookie petra, Cookie tomas, String tomasMemberId, String householdId, String recipeId) {
	}

	private static String recipesPath(String householdId) {
		return "/api/households/" + householdId + "/recipes";
	}

	private static String recipePath(String householdId, String recipeId) {
		return recipesPath(householdId) + "/" + recipeId;
	}

	/** The suffix keeps the accounts of the tests apart. */
	private Kitchen novakoviWithRecipeOfTomas(String suffix) throws Exception {
		var petra = signIn("google-petra-recipe-" + suffix, "petra-recipe-%s@example.com".formatted(suffix));
		var householdId = createNovakovi(petra);
		var email = "tomas-recipe-%s@example.com".formatted(suffix);
		var tomasMemberId = invite(petra, householdId, "Tomáš", email);
		var tomas = signIn("google-tomas-recipe-" + suffix, email);
		acceptInvitation(tomas);
		var recipeId = createdId(postJson(tomas, recipesPath(householdId), SVICKOVA));
		return new Kitchen(petra, tomas, tomasMemberId, householdId, recipeId);
	}

	/** Returns the ID of the household. */
	private String createNovakovi(Cookie petra) throws Exception {
		return createHousehold(petra, "Novákovi", "Petra");
	}

	private String createHousehold(Cookie founder, String name, String founderName) throws Exception {
		return createdId(postJson(founder, "/api/households", """
				{"name":"%s","founderName":"%s"}""".formatted(name, founderName)));
	}

	/** Returns the ID of the new member. */
	private String invite(Cookie petra, String householdId, String name, String email) throws Exception {
		return createdId(postJson(petra, "/api/households/" + householdId + "/members", """
				{"name":"%s","type":"ADULT","role":"MEMBER","email":"%s"}""".formatted(name, email)));
	}

	private void removeMember(Cookie petra, String householdId, String memberId) throws Exception {
		sendJson(delete("/api/households/" + householdId + "/members/" + memberId), petra, "")
				.andExpect(status().isNoContent());
	}

	private void acceptInvitation(Cookie signIn) throws Exception {
		var currentUser = mockMvc.perform(get("/api/me").cookie(signIn))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String invitationId = JsonPath.read(currentUser, "$.invitations[0].id");
		postJson(signIn, "/api/invitations/" + invitationId + "/accept", "").andExpect(status().isOk());
	}

	private String createdId(ResultActions response) throws Exception {
		var created = response.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(created, "$.id");
	}

	private void expectNotFound(ResultActions response) throws Exception {
		response.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	private ResultActions postJson(Cookie signIn, String path, String json) throws Exception {
		return sendJson(post(path), signIn, json);
	}

	/** Sends the CSRF token the way the FE does: reads it from the cookie and repeats it in the header. */
	private ResultActions sendJson(MockHttpServletRequestBuilder request, Cookie signIn, String json)
			throws Exception {
		var csrf = mockMvc.perform(get("/api/auth/methods")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return mockMvc.perform(request
				.cookie(signIn, csrf)
				.header("X-XSRF-TOKEN", csrf.getValue())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	/** Goes through the whole redirect flow as a browser would and returns the sign-in cookie. */
	private Cookie signIn(String subject, String email) throws Exception {
		var start = mockMvc.perform(get("/api/auth/google"))
				.andExpect(status().isFound())
				.andReturn()
				.getResponse();
		assertThat(start.getRedirectedUrl()).startsWith(GOOGLE.url("/authorize"));
		var query = UriComponentsBuilder.fromUriString(start.getRedirectedUrl()).build().getQueryParams();
		var state = UriUtils.decode(query.getFirst("state"), "UTF-8");
		var code = GOOGLE.authorize(subject, email, true, query.getFirst("nonce"));

		return mockMvc.perform(get("/api/auth/google/callback")
						.queryParam("code", code)
						.queryParam("state", state)
						.cookie(start.getCookies()))
				.andExpect(redirectedUrl("/"))
				.andReturn()
				.getResponse()
				.getCookie(AUTH_COOKIE);
	}

}
