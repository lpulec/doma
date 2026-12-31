package cz.pulec.doma.domain.model;

/** Also thrown when the invitation exists but belongs to someone else, so that its existence is not revealed. */
public class InvitationNotFoundException extends RuntimeException {

	public InvitationNotFoundException() {
		super("The invitation does not exist or the user cannot answer it.");
	}

}
