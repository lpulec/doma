package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.CurrentUser;
import java.util.Optional;
import java.util.UUID;

public interface GetCurrentUserUseCase {

	/** Returns nothing when the account no longer exists. */
	Optional<CurrentUser> getCurrentUser(UUID userId);

}
