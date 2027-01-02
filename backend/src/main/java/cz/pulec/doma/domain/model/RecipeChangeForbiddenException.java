package cz.pulec.doma.domain.model;

/** The user has access to the recipe, but only its author and administrators may edit or delete it. */
public class RecipeChangeForbiddenException extends RuntimeException {

	public RecipeChangeForbiddenException() {
		super("Only the author of the recipe and administrators may change it.");
	}

}
