package cz.pulec.doma.domain.model;

/**
 * What was asked for does not exist or the user has no access to it. Both cases must look the same to the user.
 */
public class NotFoundException extends RuntimeException {

	public NotFoundException() {
		super("Not found or not accessible.");
	}

}
