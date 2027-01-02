package cz.pulec.doma.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** The author is identified by the account, the same as for a recipe. */
public record MealPlan(UUID id, UUID householdId, UUID authorId, String authorName, String name,
		List<MealPlanRecipe> recipes, Instant createdAt) {

	public MealPlan {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(householdId, "householdId");
		Objects.requireNonNull(authorId, "authorId");
		Objects.requireNonNull(authorName, "authorName");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(createdAt, "createdAt");
		// A repeated recipe is kept once, at the place where it was first.
		recipes = recipes.stream().distinct().toList();
	}

	/** Who created the plan and when stays the same. */
	public MealPlan withContent(String newName, List<MealPlanRecipe> newRecipes) {
		return new MealPlan(id, householdId, authorId, authorName, newName, newRecipes, createdAt);
	}

	public boolean isEditableBy(Membership membership) {
		var member = membership.member();
		return member.role() == MemberRole.ADMIN || member.userId().filter(authorId::equals).isPresent();
	}

}
