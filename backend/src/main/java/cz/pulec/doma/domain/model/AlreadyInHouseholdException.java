package cz.pulec.doma.domain.model;

public class AlreadyInHouseholdException extends RuntimeException {

	private static final String MESSAGE = "The user already has a household and can have only one.";

	public AlreadyInHouseholdException() {
		super(MESSAGE);
	}

	public AlreadyInHouseholdException(Throwable cause) {
		super(MESSAGE, cause);
	}

}
