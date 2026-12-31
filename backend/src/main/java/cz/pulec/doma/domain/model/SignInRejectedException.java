package cz.pulec.doma.domain.model;

/** The person did not prove who they are, so they are not let into any account. */
public class SignInRejectedException extends RuntimeException {

	public SignInRejectedException(String message) {
		super(message);
	}

	public SignInRejectedException(String message, Throwable cause) {
		super(message, cause);
	}

}
