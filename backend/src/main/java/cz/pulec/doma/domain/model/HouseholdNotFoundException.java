package cz.pulec.doma.domain.model;

/** The household does not exist or the user has no access to it. Both cases must look the same to the user. */
public class HouseholdNotFoundException extends RuntimeException {

	public HouseholdNotFoundException() {
		super("The household does not exist or the user has no access to it.");
	}

}
