package cz.pulec.doma.domain.model;

import java.util.Objects;

/** A meal plan as a particular member sees it. */
public record MealPlanView(MealPlan plan, boolean editable) {

	public MealPlanView {
		Objects.requireNonNull(plan, "plan");
	}

}
