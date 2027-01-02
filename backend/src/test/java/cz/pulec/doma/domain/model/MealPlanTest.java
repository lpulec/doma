package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MealPlanTest {

	private static final UUID AUTHOR_ID = UUID.randomUUID();

	@Test
	void repeatedRecipeIsKeptOnceWhereItWasFirst() {
		var gulas = new MealPlanRecipe(UUID.randomUUID(), "Guláš");
		var palacinky = new MealPlanRecipe(UUID.randomUUID(), "Palačinky");

		var plan = planWith(List.of(gulas, palacinky, gulas));

		assertThat(plan.recipes()).containsExactly(gulas, palacinky);
	}

	@ParameterizedTest(name = "{0}, author: {1}")
	@CsvSource({
			"MEMBER, true,  true",
			"MEMBER, false, false",
			"ADMIN,  false, true"})
	void planIsEditableByItsAuthorAndByAdministrators(MemberRole role, boolean author, boolean editable) {
		var plan = planWith(List.of());
		var userId = author ? AUTHOR_ID : UUID.randomUUID();
		var member = new Member(UUID.randomUUID(), Optional.of(userId), "Tomáš", MemberType.ADULT, role,
				Optional.of("tomas@example.com"), MemberAccess.ACCEPTED);

		assertThat(plan.isEditableBy(new Membership(plan.householdId(), "Novákovi", member))).isEqualTo(editable);
	}

	private static MealPlan planWith(List<MealPlanRecipe> recipes) {
		return new MealPlan(UUID.randomUUID(), UUID.randomUUID(), AUTHOR_ID, "Petra", "Týden 1", recipes,
				Instant.now());
	}

}
