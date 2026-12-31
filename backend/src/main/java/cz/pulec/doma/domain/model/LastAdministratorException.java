package cz.pulec.doma.domain.model;

public class LastAdministratorException extends RuntimeException {

	private static final String MESSAGE = "The household must keep at least one administrator.";

	public LastAdministratorException() {
		super(MESSAGE);
	}

	public LastAdministratorException(Throwable cause) {
		super(MESSAGE, cause);
	}

}
