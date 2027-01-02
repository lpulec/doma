package cz.pulec.doma.application.ports.in;

import java.util.UUID;

public interface DeleteMealPlanUseCase {

	void deleteMealPlan(UUID userId, UUID householdId, UUID mealPlanId);

}
