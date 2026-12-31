package cz.pulec.doma.domain.model;

public class MemberNotFoundException extends RuntimeException {

	public MemberNotFoundException() {
		super("The household has no such member.");
	}

}
