package cz.pulec.doma.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import cz.pulec.doma.adapters.in.web.mapper.MealPlanWebMapperImpl;
import cz.pulec.doma.application.ports.in.CreateMealPlanUseCase;
import cz.pulec.doma.application.ports.in.DeleteMealPlanUseCase;
import cz.pulec.doma.application.ports.in.GetMealPlanUseCase;
import cz.pulec.doma.application.ports.in.ListMealPlansUseCase;
import cz.pulec.doma.application.ports.in.UpdateMealPlanUseCase;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.MealPlanChangeForbiddenException;
import cz.pulec.doma.domain.model.MealPlanRecipe;
import cz.pulec.doma.domain.model.MealPlanView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(MealPlanController.class)
@Import(MealPlanWebMapperImpl.class)
class MealPlanControllerTest {

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID HOUSEHOLD_ID = UUID.randomUUID();
	private static final UUID PLAN_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID RECIPE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

	/** The plan of {@link #view()} as the API returns it. */
	private static final String PLAN_JSON = """
			{"id":"00000000-0000-0000-0000-000000000001","name":"Týden 1",
			"recipes":[{"id":"00000000-0000-0000-0000-000000000002","name":"Guláš"}],
			"authorName":"Petra","createdAt":"2027-01-02T10:00:00Z","editable":true}""";

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CreateMealPlanUseCase createMealPlan;

	@MockitoBean
	private GetMealPlanUseCase getMealPlan;

	@MockitoBean
	private ListMealPlansUseCase listMealPlans;

	@MockitoBean
	private UpdateMealPlanUseCase updateMealPlan;

	@MockitoBean
	private DeleteMealPlanUseCase deleteMealPlan;

	@Test
	@DisplayName("The one where a member creates a plan and gets it back.")
	void createdPlanIsReturned() {
		given(createMealPlan.createMealPlan(USER_ID, HOUSEHOLD_ID, "Týden 1", List.of(RECIPE_ID)))
				.willReturn(view());

		var response = mvc.post().uri("/api/households/" + HOUSEHOLD_ID + "/meal-plans")
				.with(signedIn())
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Týden 1","recipeIds":["00000000-0000-0000-0000-000000000002"]}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo(PLAN_JSON);
	}

	@Test
	@DisplayName("The one where a member gets the list of plans.")
	void plansAreListed() {
		given(listMealPlans.listMealPlans(USER_ID, HOUSEHOLD_ID)).willReturn(List.of(view()));

		var response = mvc.get().uri("/api/households/" + HOUSEHOLD_ID + "/meal-plans")
				.with(signedIn())
				.exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"items":[%s]}""".formatted(PLAN_JSON));
	}

	@Test
	@DisplayName("The one where a member opens a plan.")
	void planIsRead() {
		given(getMealPlan.getMealPlan(USER_ID, HOUSEHOLD_ID, PLAN_ID)).willReturn(view());

		var response = mvc.get().uri("/api/households/" + HOUSEHOLD_ID + "/meal-plans/" + PLAN_ID)
				.with(signedIn())
				.exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo(PLAN_JSON);
	}

	@Test
	@DisplayName("The one where a name of only spaces is refused, the name is missing.")
	void nameOfOnlySpacesIsRefused() {
		var response = mvc.post().uri("/api/households/" + HOUSEHOLD_ID + "/meal-plans")
				.with(signedIn())
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"   ","recipeIds":["00000000-0000-0000-0000-000000000002"]}""")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().extractingPath("$.errors[0].field").isEqualTo("name");
		assertThat(response).bodyJson().extractingPath("$.errors[0].code").isEqualTo("REQUIRED");
		verifyNoInteractions(createMealPlan);
	}

	@Test
	@DisplayName("The one where a member changes a plan and gets it back.")
	void changedPlanIsReturned() {
		given(updateMealPlan.updateMealPlan(USER_ID, HOUSEHOLD_ID, PLAN_ID, "Týden 1", List.of(RECIPE_ID)))
				.willReturn(view());

		var response = mvc.put().uri("/api/households/" + HOUSEHOLD_ID + "/meal-plans/" + PLAN_ID)
				.with(signedIn())
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":" Týden 1 ","recipeIds":["00000000-0000-0000-0000-000000000002"]}""")
				.exchange();

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().isStrictlyEqualTo(PLAN_JSON);
	}

	@Test
	@DisplayName("The one where a member deletes a plan, and another one who may not gets 403.")
	void planIsDeletedAndForbiddenDeletionIsRefused() {
		var foreign = UUID.randomUUID();
		willThrow(new MealPlanChangeForbiddenException()).given(deleteMealPlan)
				.deleteMealPlan(USER_ID, HOUSEHOLD_ID, foreign);
		var plans = "/api/households/" + HOUSEHOLD_ID + "/meal-plans/";

		var deleted = mvc.delete().uri(plans + PLAN_ID).with(signedIn()).with(csrf()).exchange();
		var refused = mvc.delete().uri(plans + foreign).with(signedIn()).with(csrf()).exchange();

		assertThat(deleted).hasStatus(HttpStatus.NO_CONTENT);
		verify(deleteMealPlan).deleteMealPlan(USER_ID, HOUSEHOLD_ID, PLAN_ID);
		assertThat(refused).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(refused).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
	}

	private static RequestPostProcessor signedIn() {
		return authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()));
	}

	private static MealPlanView view() {
		var plan = new MealPlan(PLAN_ID, HOUSEHOLD_ID, USER_ID, "Petra", "Týden 1",
				List.of(new MealPlanRecipe(RECIPE_ID, "Guláš")), Instant.parse("2027-01-02T10:00:00Z"));
		return new MealPlanView(plan, true);
	}

}
