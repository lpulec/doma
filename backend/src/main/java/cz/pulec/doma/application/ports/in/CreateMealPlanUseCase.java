package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.MealPlanView;
import java.util.List;
import java.util.UUID;

public interface CreateMealPlanUseCase {

	MealPlanView createMealPlan(UUID userId, UUID householdId, String name, List<UUID> recipeIds);

}
