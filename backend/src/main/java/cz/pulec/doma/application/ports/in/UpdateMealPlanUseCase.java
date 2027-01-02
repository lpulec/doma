package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.MealPlanView;
import java.util.List;
import java.util.UUID;

public interface UpdateMealPlanUseCase {

	MealPlanView updateMealPlan(UUID userId, UUID householdId, UUID mealPlanId, String name, List<UUID> recipeIds);

}
