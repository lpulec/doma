package cz.pulec.doma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("Meal plans")
class MealPlanAcceptanceIT extends HouseholdAcceptanceTest {

	@Nested
	@DisplayName("Should let every member with access create and view the plans of the household")
	class ShouldLetEveryMemberWithAccessCreateAndViewPlans {

		@Test
		@DisplayName("The one where Tomáš creates \"Týden 1\" from Guláš and Palačinky. Petra sees both recipes in "
				+ "this order, Tomáš as the author and the date.")
		void planOfMemberIsSeenWithRecipesAuthorAndDate() throws Exception {
			var petra = signIn("google-petra-plan-creates", "petra-plan-creates@example.com");
			var householdId = createNovakovi(petra);
			invite(petra, householdId, "Tomáš", "tomas-plan-creates@example.com");
			var tomas = signIn("google-tomas-plan-creates", "tomas-plan-creates@example.com");
			acceptInvitation(tomas);
			var gulas = addRecipe(petra, householdId, "Guláš");
			var palacinky = addRecipe(petra, householdId, "Palačinky");

			// The database keeps less precise time than the application, hence the truncation.
			var before = Instant.now().truncatedTo(ChronoUnit.MILLIS);
			var planId = createdId(createPlan(tomas, householdId, "Týden 1", gulas, palacinky));
			var after = Instant.now().plusMillis(1);

			mockMvc.perform(get(plansPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items.length()").value(1))
					.andExpect(jsonPath("$.items[0].id").value(planId))
					.andExpect(jsonPath("$.items[0].name").value("Týden 1"))
					.andExpect(jsonPath("$.items[0].recipes[*].id", equalTo(List.of(gulas, palacinky))))
					.andExpect(jsonPath("$.items[0].recipes[*].name", equalTo(List.of("Guláš", "Palačinky"))))
					.andExpect(jsonPath("$.items[0].authorName").value("Tomáš"));
			var plan = mockMvc.perform(get(planPath(householdId, planId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Týden 1"))
					.andExpect(jsonPath("$.recipes[*].name", equalTo(List.of("Guláš", "Palačinky"))))
					.andExpect(jsonPath("$.authorName").value("Tomáš"))
					.andReturn()
					.getResponse()
					.getContentAsString();
			String createdAt = JsonPath.read(plan, "$.createdAt");
			assertThat(Instant.parse(createdAt)).isBetween(before, after);
		}

		@Test
		@DisplayName("The one where Petra creates another plan later and it is listed above \"Týden 1\".")
		void newerPlanIsListedFirst() throws Exception {
			var petra = signIn("google-petra-plan-order", "petra-plan-order@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");
			createdId(createPlan(petra, householdId, "Týden 1", gulas));

			createdId(createPlan(petra, householdId, "Týden 2", gulas));

			mockMvc.perform(get(plansPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items[*].name", equalTo(List.of("Týden 2", "Týden 1"))));
		}

		@Test
		@DisplayName("The one where Jana has not accepted the invitation and can neither view nor create plans.")
		void invitedMemberCanNeitherViewNorCreatePlans() throws Exception {
			var petra = signIn("google-petra-plan-invites", "petra-plan-invites@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");
			var planId = createdId(createPlan(petra, householdId, "Týden 1", gulas));
			invite(petra, householdId, "Jana", "jana-plan-invites@example.com");
			var jana = signIn("google-jana-plan-invites", "jana-plan-invites@example.com");

			expectNotFound(mockMvc.perform(get(plansPath(householdId)).cookie(jana)));
			expectNotFound(mockMvc.perform(get(planPath(householdId, planId)).cookie(jana)));
			expectNotFound(createPlan(jana, householdId, "Týden 2", gulas));

			// Nothing Jana tried has been saved.
			mockMvc.perform(get(plansPath(householdId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items[*].name", equalTo(List.of("Týden 1"))));
		}

	}

	@Nested
	@DisplayName("Must have a name and at least one recipe, each only once")
	class MustHaveANameAndAtLeastOneRecipeEachOnlyOnce {

		@Test
		@DisplayName("The one where \"Týden 1\" with Guláš and Palačinky is created.")
		void planWithNameAndRecipesIsCreated() throws Exception {
			var petra = signIn("google-petra-plan-valid", "petra-plan-valid@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");
			var palacinky = addRecipe(petra, householdId, "Palačinky");

			var planId = createdId(createPlan(petra, householdId, "Týden 1", gulas, palacinky));

			expectPlan(petra, householdId, planId, "Týden 1", "Guláš", "Palačinky");
		}

		@Test
		@DisplayName("The one where Guláš is chosen twice and is there once.")
		void repeatedRecipeIsKeptOnce() throws Exception {
			var petra = signIn("google-petra-plan-repeats", "petra-plan-repeats@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");

			var planId = createdId(createPlan(petra, householdId, "Týden 1", gulas, gulas));

			expectPlan(petra, householdId, planId, "Týden 1", "Guláš");
		}

		@Test
		@DisplayName("The one where a name of only spaces is refused, the name is missing.")
		void nameOfOnlySpacesIsRefused() throws Exception {
			var petra = signIn("google-petra-plan-spaces", "petra-plan-spaces@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");

			var response = createPlan(petra, householdId, "   ", gulas);

			expectRefused(response, "name", "REQUIRED");
			expectNoPlans(petra, householdId);
		}

		@Test
		@DisplayName("The one where a plan without a recipe is refused, a recipe is missing.")
		void planWithoutRecipeIsRefused() throws Exception {
			var petra = signIn("google-petra-plan-empty", "petra-plan-empty@example.com");
			var householdId = createNovakovi(petra);

			var response = createPlan(petra, householdId, "Týden 1");

			expectRefused(response, "recipeIds", "REQUIRED");
			expectNoPlans(petra, householdId);
		}

		@Test
		@DisplayName("The one where a name of 101 characters is refused, the name is too long.")
		void tooLongNameIsRefused() throws Exception {
			var petra = signIn("google-petra-plan-long", "petra-plan-long@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");

			var response = createPlan(petra, householdId, "a".repeat(101), gulas);

			expectRefused(response, "name", "TOO_LONG");
			expectNoPlans(petra, householdId);
		}

		@Test
		@DisplayName("The one where 51 different recipes are refused, 50 is the most.")
		void moreThanFiftyRecipesAreRefused() throws Exception {
			var petra = signIn("google-petra-plan-many", "petra-plan-many@example.com");
			var householdId = createNovakovi(petra);
			var recipeIds = new String[51];
			for (var i = 0; i < recipeIds.length; i++) {
				recipeIds[i] = addRecipe(petra, householdId, "Recept " + i);
			}

			var response = createPlan(petra, householdId, "Týden 1", recipeIds);

			expectRefused(response, "recipeIds", "TOO_LONG");
			expectNoPlans(petra, householdId);
		}

		private void expectPlan(Cookie who, String householdId, String planId, String name, String... recipeNames)
				throws Exception {
			mockMvc.perform(get(planPath(householdId, planId)).cookie(who))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value(name))
					.andExpect(jsonPath("$.recipes[*].name", equalTo(List.of(recipeNames))));
		}

		private void expectRefused(ResultActions response, String field, String code) throws Exception {
			response.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.errors[0].field").value(field))
					.andExpect(jsonPath("$.errors[0].code").value(code));
		}

		private void expectNoPlans(Cookie who, String householdId) throws Exception {
			mockMvc.perform(get(plansPath(householdId)).cookie(who))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items.length()").value(0));
		}

	}

	@Nested
	@DisplayName("Must be edited and deleted only by its author and administrators")
	class MustBeEditedAndDeletedOnlyByAuthorAndAdministrators {

		@Test
		@DisplayName("The one where Tomáš changes and deletes his own plan.")
		void authorMayEditAndDelete() throws Exception {
			var kitchen = novakoviWithPlanOfTomas("author");

			expectEdited(kitchen, kitchen.tomas());
			expectDeleted(kitchen, kitchen.tomas());
		}

		@Test
		@DisplayName("The one where Petra (administrator) changes Tomáš's plan and Tomáš stays the author.")
		void administratorMayEditAndDeleteAndAuthorStays() throws Exception {
			var kitchen = novakoviWithPlanOfTomas("admin");

			expectEdited(kitchen, kitchen.petra());
			expectDeleted(kitchen, kitchen.petra());
		}

		@Test
		@DisplayName("The one where Lucie (member) is refused, she can only view Tomáš's plan.")
		void otherMemberMayOnlyView() throws Exception {
			var kitchen = novakoviWithPlanOfTomas("other");
			var email = "lucie-plan-other@example.com";
			invite(kitchen.petra(), kitchen.householdId(), "Lucie", email);
			var lucie = signIn("google-lucie-plan-other", email);
			acceptInvitation(lucie);
			var path = planPath(kitchen.householdId(), kitchen.planId());

			expectForbidden(editPlan(kitchen, lucie));
			expectForbidden(sendJson(delete(path), lucie, ""));

			mockMvc.perform(get(path).cookie(lucie))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Týden 1"))
					.andExpect(jsonPath("$.editable").value(false));
		}

		private ResultActions editPlan(Kitchen kitchen, Cookie who) throws Exception {
			return sendJson(put(planPath(kitchen.householdId(), kitchen.planId())), who, """
					{"name":"Týden 2","recipeIds":["%s","%s"]}""".formatted(kitchen.palacinky(), kitchen.gulas()));
		}

		private void expectEdited(Kitchen kitchen, Cookie who) throws Exception {
			editPlan(kitchen, who).andExpect(status().isOk());
			mockMvc.perform(get(planPath(kitchen.householdId(), kitchen.planId())).cookie(who))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Týden 2"))
					.andExpect(jsonPath("$.recipes[*].name", equalTo(List.of("Palačinky", "Guláš"))))
					.andExpect(jsonPath("$.authorName").value("Tomáš"))
					.andExpect(jsonPath("$.editable").value(true));
		}

		private void expectDeleted(Kitchen kitchen, Cookie who) throws Exception {
			var path = planPath(kitchen.householdId(), kitchen.planId());
			sendJson(delete(path), who, "").andExpect(status().isNoContent());
			expectNotFound(mockMvc.perform(get(path).cookie(kitchen.petra())));
		}

		private void expectForbidden(ResultActions response) throws Exception {
			response.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
		}

		private Kitchen novakoviWithPlanOfTomas(String suffix) throws Exception {
			var petra = signIn("google-petra-plan-" + suffix, "petra-plan-%s@example.com".formatted(suffix));
			var householdId = createNovakovi(petra);
			var email = "tomas-plan-%s@example.com".formatted(suffix);
			invite(petra, householdId, "Tomáš", email);
			var tomas = signIn("google-tomas-plan-" + suffix, email);
			acceptInvitation(tomas);
			var gulas = addRecipe(petra, householdId, "Guláš");
			var palacinky = addRecipe(petra, householdId, "Palačinky");
			var planId = createdId(createPlan(tomas, householdId, "Týden 1", gulas));
			return new Kitchen(petra, tomas, householdId, planId, gulas, palacinky);
		}

	}

	@Nested
	@DisplayName("Should lose a recipe which is deleted")
	class ShouldLoseDeletedRecipe {

		@Test
		@DisplayName("The one where Palačinky is deleted and \"Týden 1\" keeps only Guláš.")
		void deletedRecipeLeavesThePlan() throws Exception {
			var petra = signIn("google-petra-lose", "petra-lose@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");
			var palacinky = addRecipe(petra, householdId, "Palačinky");
			var planId = createdId(createPlan(petra, householdId, "Týden 1", gulas, palacinky));

			deleteRecipe(petra, householdId, palacinky);

			mockMvc.perform(get(planPath(householdId, planId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.recipes[*].name", equalTo(List.of("Guláš"))));
		}

		@Test
		@DisplayName("The one where the last recipe is deleted. The plan stays without recipes, and a "
				+ "shopping list cannot be created from it.")
		void planStaysWithoutRecipes() throws Exception {
			var petra = signIn("google-petra-lose-last", "petra-lose-last@example.com");
			var householdId = createNovakovi(petra);
			var gulas = addRecipe(petra, householdId, "Guláš");
			var planId = createdId(createPlan(petra, householdId, "Týden 1", gulas));

			deleteRecipe(petra, householdId, gulas);

			mockMvc.perform(get(planPath(householdId, planId)).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Týden 1"))
					.andExpect(jsonPath("$.recipes", equalTo(List.of())));
			postJson(petra, "/api/households/" + householdId + "/shopping-lists/from-meal-plans", """
					{"name":"Nákup","mealPlanIds":["%s"]}""".formatted(planId))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.errors[0].field").value("mealPlanIds[0]"));
		}

		private void deleteRecipe(Cookie who, String householdId, String recipeId) throws Exception {
			var path = "/api/households/%s/recipes/%s".formatted(householdId, recipeId);
			sendJson(delete(path), who, "").andExpect(status().isNoContent());
		}

	}

	private record Kitchen(Cookie petra, Cookie tomas, String householdId, String planId, String gulas,
			String palacinky) {
	}

	private static String plansPath(String householdId) {
		return "/api/households/" + householdId + "/meal-plans";
	}

	private static String planPath(String householdId, String planId) {
		return plansPath(householdId) + "/" + planId;
	}

	private ResultActions createPlan(Cookie who, String householdId, String name, String... recipeIds)
			throws Exception {
		// Writes the IDs as a JSON array, which is empty when there are none.
		var ids = Arrays.stream(recipeIds).map("\"%s\""::formatted).collect(Collectors.joining(",", "[", "]"));
		return postJson(who, plansPath(householdId), """
				{"name":"%s","recipeIds":%s}""".formatted(name, ids));
	}

	/** Returns the ID of the recipe. */
	private String addRecipe(Cookie who, String householdId, String name) throws Exception {
		return createdId(postJson(who, "/api/households/" + householdId + "/recipes", """
				{"name":"%s","portions":4,"difficulty":"LOW","labels":[],\
				"ingredients":[{"name":"Mouka","amount":200,"unit":"g"}]}""".formatted(name)));
	}

}
