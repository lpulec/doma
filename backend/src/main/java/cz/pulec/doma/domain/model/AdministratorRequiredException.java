package cz.pulec.doma.domain.model;

/** The user has access to the household, but only its administrator may do this. */
public class AdministratorRequiredException extends RuntimeException {

	public AdministratorRequiredException() {
		super("Only an administrator of the household may do this.");
	}

}
