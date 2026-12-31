package cz.pulec.doma.domain.model;

/** The signed-in user has no account any more, although their sign-in is still valid. */
public class AccountNotFoundException extends RuntimeException {

	public AccountNotFoundException() {
		super("The account no longer exists.");
	}

}
