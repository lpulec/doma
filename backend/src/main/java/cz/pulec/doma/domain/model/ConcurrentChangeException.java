package cz.pulec.doma.domain.model;

public class ConcurrentChangeException extends RuntimeException {

	private static final String MESSAGE = "Someone else has changed the same member in the meantime.";

	public ConcurrentChangeException(Throwable cause) {
		super(MESSAGE, cause);
	}

}
