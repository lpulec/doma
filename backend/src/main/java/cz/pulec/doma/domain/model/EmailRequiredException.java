package cz.pulec.doma.domain.model;

public class EmailRequiredException extends RuntimeException {

	public EmailRequiredException() {
		super("An adult must have an e-mail.");
	}

}
