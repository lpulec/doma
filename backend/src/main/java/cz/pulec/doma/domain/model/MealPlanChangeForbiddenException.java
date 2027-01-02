package cz.pulec.doma.domain.model;

/** The user has access to the meal plan, but only its author and administrators may edit or delete it. */
public class MealPlanChangeForbiddenException extends RuntimeException {

	public MealPlanChangeForbiddenException() {
		super("Only the author of the meal plan and administrators may change it.");
	}

}
