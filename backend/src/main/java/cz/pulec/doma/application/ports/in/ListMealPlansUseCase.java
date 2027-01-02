package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.MealPlanView;
import java.util.List;
import java.util.UUID;

public interface ListMealPlansUseCase {

	/** The newest plans come first. */
	List<MealPlanView> listMealPlans(UUID userId, UUID householdId);

}
