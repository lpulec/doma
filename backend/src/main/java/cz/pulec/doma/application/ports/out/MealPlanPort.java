package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.MealPlan;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface MealPlanPort {

	void save(MealPlan mealPlan);

	/** The newest plans come first. */
	List<MealPlan> findAll(UUID householdId);

	Optional<MealPlan> find(UUID householdId, UUID mealPlanId);

	/** The recipes, in their order, of those of the plans which the household has, by the ID of the plan. */
	Map<UUID, List<UUID>> findRecipeIds(UUID householdId, Collection<UUID> mealPlanIds);

	void delete(UUID householdId, UUID mealPlanId);

	/** Changes the stored name of the author in all their plans in the household, not the plans' version. */
	void renameAuthor(UUID householdId, UUID authorId, String authorName);

}
