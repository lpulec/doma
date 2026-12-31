package cz.pulec.doma.domain.model;

public class ChildCannotBeAdministratorException extends RuntimeException {

	public ChildCannotBeAdministratorException() {
		super("A child cannot be an administrator of a household.");
	}

}
