package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.MealPlanView;
import java.util.UUID;

public interface GetMealPlanUseCase {

	MealPlanView getMealPlan(UUID userId, UUID householdId, UUID mealPlanId);

}
