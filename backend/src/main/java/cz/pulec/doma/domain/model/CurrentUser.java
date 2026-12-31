package cz.pulec.doma.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** The account of the signed-in user with everything that decides where they continue after signing in. */
public record CurrentUser(UserAccount account, Optional<Membership> membership, List<Invitation> invitations) {

	public CurrentUser {
		Objects.requireNonNull(account, "account");
		Objects.requireNonNull(membership, "membership");
		invitations = List.copyOf(invitations);
	}

}
