package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.MealPlanChangeForbiddenException;
import cz.pulec.doma.domain.model.MealPlanRecipe;
import cz.pulec.doma.domain.model.MealPlanView;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberAccess;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.UnavailableRecipeException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MealPlanServiceTest {

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID HOUSEHOLD_ID = UUID.randomUUID();

	@Mock
	private HouseholdPort householdPort;
	@Mock
	private MealPlanPort mealPlanPort;
	@Mock
	private RecipePort recipePort;
	@InjectMocks
	private MealPlanService service;

	@Test
	void createdPlanKeepsTheAccountAndNameOfTheMemberAndTheDate() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		var before = Instant.now();

		var plan = service.createMealPlan(USER_ID, HOUSEHOLD_ID, "Týden 1", List.of()).plan();

		assertThat(plan.householdId()).isEqualTo(HOUSEHOLD_ID);
		assertThat(plan.authorId()).isEqualTo(USER_ID);
		assertThat(plan.authorName()).isEqualTo("Tomáš");
		assertThat(plan.name()).isEqualTo("Týden 1", List.of());
		assertThat(plan.createdAt()).isBetween(before, Instant.now());
		verify(mealPlanPort).save(plan);
	}

	@Test
	void createdPlanHasItsRecipesInTheChosenOrderWithTheirNames() {
		var gulas = UUID.randomUUID();
		var palacinky = UUID.randomUUID();
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(recipePort.findNames(HOUSEHOLD_ID, List.of(gulas, palacinky)))
				.willReturn(Map.of(palacinky, "Palačinky", gulas, "Guláš"));

		var plan = service.createMealPlan(USER_ID, HOUSEHOLD_ID, "Týden 1", List.of(gulas, palacinky)).plan();

		assertThat(plan.recipes()).containsExactly(new MealPlanRecipe(gulas, "Guláš"),
				new MealPlanRecipe(palacinky, "Palačinky"));
	}

	@Test
	void createdPlanIsEditableByTheMemberWhoCreatedIt() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));

		var view = service.createMealPlan(USER_ID, HOUSEHOLD_ID, "Týden 1", List.of());

		assertThat(view.editable()).isTrue();
	}

	@Test
	void userWithMembershipOnlyElsewhereCannotCreateAPlan() {
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(UUID.randomUUID())));

		assertThatThrownBy(() -> service.createMealPlan(USER_ID, HOUSEHOLD_ID, "Týden 1", List.of()))
				.isInstanceOf(NotFoundException.class);

		verifyNoInteractions(mealPlanPort);
	}

	@Test
	void memberGetsThePlansOfTheHouseholdAndAUserOfAnotherOneDoesNot() {
		var plan = new MealPlan(UUID.randomUUID(), HOUSEHOLD_ID, UUID.randomUUID(), "Petra", "Týden 1", List.of(),
				Instant.now());
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(mealPlanPort.findAll(HOUSEHOLD_ID)).willReturn(List.of(plan));

		assertThat(service.listMealPlans(USER_ID, HOUSEHOLD_ID)).containsExactly(new MealPlanView(plan, false));
		assertThatThrownBy(() -> service.listMealPlans(USER_ID, UUID.randomUUID()))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void memberReadsAPlanOfTheHouseholdAndGetsNotFoundForAnyOtherId() {
		var plan = new MealPlan(UUID.randomUUID(), HOUSEHOLD_ID, USER_ID, "Tomáš", "Týden 1", List.of(),
				Instant.now());
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(mealPlanPort.find(eq(HOUSEHOLD_ID), any()))
				.willAnswer(call -> Optional.of(plan).filter(found -> found.id().equals(call.getArgument(1))));

		assertThat(service.getMealPlan(USER_ID, HOUSEHOLD_ID, plan.id())).isEqualTo(new MealPlanView(plan, true));
		assertThatThrownBy(() -> service.getMealPlan(USER_ID, HOUSEHOLD_ID, UUID.randomUUID()))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void editByAnAdministratorKeepsTheAuthorAndTheDate() {
		var gulas = UUID.randomUUID();
		var plan = planOf(UUID.randomUUID());
		given(householdPort.findMembership(USER_ID))
				.willReturn(Optional.of(membership(HOUSEHOLD_ID, MemberRole.ADMIN)));
		given(mealPlanPort.find(HOUSEHOLD_ID, plan.id())).willReturn(Optional.of(plan));
		given(recipePort.findNames(HOUSEHOLD_ID, List.of(gulas))).willReturn(Map.of(gulas, "Guláš"));

		var view = service.updateMealPlan(USER_ID, HOUSEHOLD_ID, plan.id(), "Týden 2", List.of(gulas));

		var edited = new MealPlan(plan.id(), HOUSEHOLD_ID, plan.authorId(), "Petra", "Týden 2",
				List.of(new MealPlanRecipe(gulas, "Guláš")), plan.createdAt());
		assertThat(view).isEqualTo(new MealPlanView(edited, true));
		verify(mealPlanPort).save(edited);
	}

	@Test
	void anotherMemberCannotEditAPlan() {
		var plan = planOf(UUID.randomUUID());
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(mealPlanPort.find(HOUSEHOLD_ID, plan.id())).willReturn(Optional.of(plan));

		assertThatThrownBy(() -> service.updateMealPlan(USER_ID, HOUSEHOLD_ID, plan.id(), "Týden 2", List.of()))
				.isInstanceOf(MealPlanChangeForbiddenException.class);

		verify(mealPlanPort, never()).save(any());
	}

	@Test
	void planIsDeletedByItsAuthorButNotByAnotherMember() {
		var own = planOf(USER_ID);
		var foreign = planOf(UUID.randomUUID());
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(mealPlanPort.find(HOUSEHOLD_ID, own.id())).willReturn(Optional.of(own));
		given(mealPlanPort.find(HOUSEHOLD_ID, foreign.id())).willReturn(Optional.of(foreign));

		service.deleteMealPlan(USER_ID, HOUSEHOLD_ID, own.id());

		verify(mealPlanPort).delete(HOUSEHOLD_ID, own.id());
		assertThatThrownBy(() -> service.deleteMealPlan(USER_ID, HOUSEHOLD_ID, foreign.id()))
				.isInstanceOf(MealPlanChangeForbiddenException.class);
		verify(mealPlanPort, never()).delete(HOUSEHOLD_ID, foreign.id());
	}

	private static MealPlan planOf(UUID authorId) {
		return new MealPlan(UUID.randomUUID(), HOUSEHOLD_ID, authorId, "Petra", "Týden 1", List.of(),
				Instant.parse("2027-01-01T10:00:00Z"));
	}

	private static Membership membership(UUID householdId) {
		return membership(householdId, MemberRole.MEMBER);
	}

	private static Membership membership(UUID householdId, MemberRole role) {
		var member = new Member(UUID.randomUUID(), Optional.of(USER_ID), "Tomáš", MemberType.ADULT, role,
				Optional.of("tomas@example.com"), MemberAccess.ACCEPTED);
		return new Membership(householdId, "Novákovi", member);
	}

	@Test
	void recipeWhichTheHouseholdDoesNotHaveIsRefusedAtItsPosition() {
		var gulas = UUID.randomUUID();
		var foreign = UUID.randomUUID();
		given(householdPort.findMembership(USER_ID)).willReturn(Optional.of(membership(HOUSEHOLD_ID)));
		given(recipePort.findNames(HOUSEHOLD_ID, List.of(gulas, foreign))).willReturn(Map.of(gulas, "Guláš"));

		assertThatExceptionOfType(UnavailableRecipeException.class)
				.isThrownBy(() -> service.createMealPlan(USER_ID, HOUSEHOLD_ID, "Týden 1", List.of(gulas, foreign)))
				.extracting(UnavailableRecipeException::index)
				.isEqualTo(1);
		verify(mealPlanPort, never()).save(any());
	}

}
