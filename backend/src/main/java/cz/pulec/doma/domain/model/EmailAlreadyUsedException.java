package cz.pulec.doma.domain.model;

public class EmailAlreadyUsedException extends RuntimeException {

	private static final String MESSAGE = "Another member of the household already has this e-mail.";

	public EmailAlreadyUsedException() {
		super(MESSAGE);
	}

	public EmailAlreadyUsedException(Throwable cause) {
		super(MESSAGE, cause);
	}

}
