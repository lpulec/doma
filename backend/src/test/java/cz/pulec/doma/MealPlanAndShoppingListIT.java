package cz.pulec.doma;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** The technical decisions of meal plans and shopping lists which no example of their rules shows. */
class MealPlanAndShoppingListIT extends HouseholdAcceptanceTest {

	@Test
	@DisplayName("The one where a removed member returns under a new name, which their plans and lists then show.")
	void returningMemberIsShownUnderTheNewName() throws Exception {
		var petra = signIn("google-petra-returning", "petra-returning@example.com");
		var householdId = createNovakovi(petra);
		var household = "/api/households/" + householdId;
		var email = "tomas-returning@example.com";
		invite(petra, householdId, "Tomáš", email);
		var tomas = signIn("google-tomas-returning", email);
		acceptInvitation(tomas);
		var recipeId = createdId(postJson(petra, household + "/recipes", """
				{"name":"Guláš","portions":4,"difficulty":"LOW","labels":[],"ingredients":[{"name":"Maso"}]}"""));
		var planId = createdId(postJson(tomas, household + "/meal-plans", """
				{"name":"Týden 1","recipeIds":["%s"]}""".formatted(recipeId)));
		var listId = createdId(postJson(tomas, household + "/shopping-lists", """
				{"name":"Nákup","items":[{"name":"Sůl"}]}"""));
		sendJson(put(household + "/shopping-lists/" + listId), tomas, """
				{"name":"Sobota","version":0,"items":[]}""").andExpect(status().isOk());
		var members = mockMvc.perform(get(household).cookie(petra))
				.andReturn()
				.getResponse()
				.getContentAsString();
		List<String> tomasIds = JsonPath.read(members, "$.members[?(@.name == 'Tomáš')].id");
		sendJson(delete(household + "/members/" + tomasIds.getFirst()), petra, "")
				.andExpect(status().isNoContent());

		invite(petra, householdId, "Tom", email);
		acceptInvitation(tomas);

		mockMvc.perform(get(household + "/meal-plans/" + planId).cookie(petra))
				.andExpect(jsonPath("$.authorName").value("Tom"))
				.andExpect(jsonPath("$.editable").value(true));
		mockMvc.perform(get(household + "/shopping-lists/" + listId).cookie(petra))
				.andExpect(jsonPath("$.authorName").value("Tom"))
				.andExpect(jsonPath("$.updatedByName").value("Tom"));
	}

	@Test
	@DisplayName("The one where a change without a CSRF token is refused.")
	void changeWithoutCsrfTokenIsForbidden() throws Exception {
		var petra = signIn("google-petra-csrf-lists", "petra-csrf-lists@example.com");
		var household = "/api/households/" + createNovakovi(petra);

		for (var path : List.of("/meal-plans", "/shopping-lists")) {
			mockMvc.perform(post(household + path).cookie(petra)
							.contentType(MediaType.APPLICATION_JSON)
							.content("{}"))
					.andExpect(status().isForbidden());
		}
	}

}
